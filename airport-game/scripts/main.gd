extends Control

const Sim = preload("res://scripts/simulation.gd")
const MapView = preload("res://scripts/airport_map.gd")
const BG = Color("081523")
const PANEL = Color("102637")
const PANEL_HI = Color("163448")
const INK = Color("e4eff2")
const MUTED = Color("88a7b5")
const TEAL = Color("58e7cf")
const AMBER = Color("ffbd75")
const RED = Color("f59193")
const REGULAR = preload("res://assets/Barlow-Regular.ttf")
const DISPLAY = preload("res://assets/BarlowCondensed-SemiBold.ttf")
const SETTINGS_PATH = "user://settings.json"
var sim = Sim.new()
var world: Control
var shell: Control
var overlay: Control
var cash_label: Label
var rep_label: Label
var clock_label: Label
var flights_box: VBoxContainer
var details_box: VBoxContainer
var status_label: Label
var runway_label: Label
var dispatch_title: Label
var dispatch_button: Button
var speed_button: Button
var contracts_button: Button
var list_labels: Dictionary = {}
var service_buttons: Dictionary = {}
var flight_signature: String = ""
var detail_signature: String = ""
var speed: float = 1.0
var last_speed: float = 1.0
var auto_save_clock: float = 0.0
var ui_clock: float = 0.0
var is_playing: bool = false
var show_end: bool = false
var reduced_motion: bool = false
var sound_on: bool = true
var night: bool = false
var has_save: bool = false
var sound: AudioStreamPlayer
var background_suspended: bool = false
var notice_clock: float = 0.0

func _ready() -> void:
	Engine.max_fps = 60
	RenderingServer.set_default_clear_color(BG)
	get_tree().auto_accept_quit = false
	get_tree().quit_on_go_back = false
	var theme = Theme.new()
	theme.default_font = REGULAR
	theme.default_font_size = 17
	theme.set_color("font_color", "Label", INK)
	theme.set_color("font_color", "Button", INK)
	theme.set_color("font_hover_color", "Button", TEAL)
	theme.set_color("font_disabled_color", "Button", Color("66838e"))
	theme.set_stylebox("normal", "Button", style(PANEL_HI,Color("294d60"),12,10))
	theme.set_stylebox("hover", "Button", style(Color("1c4254"),TEAL,12,10))
	theme.set_stylebox("pressed", "Button", style(Color("245262"),TEAL,12,10))
	theme.set_stylebox("disabled", "Button", style(Color("102330"),Color("213c49"),12,10))
	theme.set_stylebox("focus", "Button", style(Color(0,0,0,0),TEAL,12,10))
	theme.set_constant("separation", "VBoxContainer", 10)
	theme.set_constant("separation", "HBoxContainer", 10)
	self.theme = theme
	_load_settings()
	sim.event.connect(_on_event)
	sound = AudioStreamPlayer.new()
	add_child(sound)
	var tone = AudioStreamWAV.new()
	tone.format = AudioStreamWAV.FORMAT_16_BITS
	tone.mix_rate = 22050
	var bytes = PackedByteArray()
	bytes.resize(2205 * 2)
	for i in range(2205):
		var value = sin(float(i)/22050.0*TAU*660.0)*sin(float(i)/2205*PI)*0.065
		bytes.encode_s16(i*2,int(value*32767))
	tone.data = bytes
	sound.stream = tone
	has_save = sim.load_game()
	print("SKYPORT_SAVE_LOADED=",str(has_save).to_lower())
	show_title()
	if "--showcase" in OS.get_cmdline_user_args():
		_start_game(false)
		_showcase()
		if "--capture" in OS.get_cmdline_user_args():
			await get_tree().create_timer(1.5).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-gameplay.png")
			print("SKYPORT_CAPTURE=",OS.get_user_data_dir(),"/skyport-gameplay.png")
			get_tree().quit()

func style(color: Color, border: Color = Color("254456"), radius: int = 16, padding: int = 16) -> StyleBoxFlat:
	var s = StyleBoxFlat.new()
	s.bg_color = color
	s.border_color = border
	s.set_border_width_all(1)
	s.set_corner_radius_all(radius)
	s.content_margin_left = padding; s.content_margin_right = padding
	s.content_margin_top = padding; s.content_margin_bottom = padding
	return s

func label(value: String, font_size: int = 18, color: Color = INK, display: bool = false) -> Label:
	var l = Label.new()
	l.text = value
	l.add_theme_font_size_override("font_size",font_size)
	l.add_theme_color_override("font_color",color)
	if display: l.add_theme_font_override("font",DISPLAY)
	return l

func paragraph(value: String, font_size: int = 17, color: Color = MUTED) -> Label:
	var l = label(value,font_size,color)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	return l

func button(value: String, callback: Callable, primary: bool = false) -> Button:
	var b = Button.new()
	b.text = value
	b.custom_minimum_size.y = 48
	b.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	if primary:
		b.add_theme_stylebox_override("normal",style(TEAL,TEAL,12,12))
		b.add_theme_stylebox_override("hover",style(TEAL.lightened(.12),TEAL,12,12))
		b.add_theme_stylebox_override("pressed",style(TEAL.darkened(.12),TEAL,12,12))
		b.add_theme_color_override("font_color",BG)
		b.add_theme_color_override("font_hover_color",BG)
		b.add_theme_color_override("font_pressed_color",BG)
	b.pressed.connect(func():
		_click_sound()
		callback.call_deferred())
	return b

func panel(color: Color = PANEL) -> PanelContainer:
	var p = PanelContainer.new()
	p.add_theme_stylebox_override("panel",style(color))
	return p

func clear_shell() -> void:
	if is_instance_valid(overlay): overlay.queue_free()
	overlay = null
	if is_instance_valid(shell):
		remove_child(shell); shell.queue_free()

func show_title() -> void:
	clear_shell()
	is_playing = false
	shell = Control.new(); shell.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); add_child(shell)
	var cover = TextureRect.new()
	cover.texture = preload("res://assets/airport_cover.jpg")
	cover.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	cover.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	cover.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	shell.add_child(cover)
	var shade = ColorRect.new(); shade.color = Color(.015,.04,.075,.72)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); shell.add_child(shade)
	var margin = MarginContainer.new(); margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	margin.add_theme_constant_override("margin_left",76); margin.add_theme_constant_override("margin_top",54)
	margin.add_theme_constant_override("margin_right",76); margin.add_theme_constant_override("margin_bottom",38)
	shell.add_child(margin)
	var v = VBoxContainer.new(); margin.add_child(v)
	v.add_child(label("S K Y P O R T     /     AIRPORT OPERATIONS",17,TEAL,true))
	var spacer = Control.new(); spacer.size_flags_vertical = Control.SIZE_EXPAND_FILL; v.add_child(spacer)
	v.add_child(label("YOUR AIRPORT.\nYOUR CLEARANCE.",76,INK,true))
	v.add_child(label("Bring the coast to life. One perfect turnaround at a time.",22,Color("b9d3dc")))
	v.add_child(label("LAND  /  SERVICE  /  DEPART  /  EXPAND",17,TEAL,true))
	var gap = Control.new(); gap.custom_minimum_size.y = 20; v.add_child(gap)
	var actions = HBoxContainer.new(); v.add_child(actions)
	var play = button("CONTINUE SHIFT  →" if has_save else "START YOUR AIRPORT  →",func(): _start_game(not has_save),true)
	play.custom_minimum_size = Vector2(290,60); actions.add_child(play)
	actions.add_child(button("HOW TO PLAY",func(): show_help()))
	if has_save: actions.add_child(button("NEW AIRPORT",func(): confirm_reset()))
	actions.add_child(button("SETTINGS",func(): show_settings()))
	var spacer2 = Control.new(); spacer2.custom_minimum_size.y = 30; v.add_child(spacer2)
	v.add_child(label("OFFLINE • NO ADS • NO IN-APP PURCHASES                      ORIGINAL GAME / v1.0.0",14,MUTED,true))

func _start_game(fresh: bool) -> void:
	clear_shell()
	if fresh: sim.reset_game()
	is_playing = true; show_end = false; speed = 1.0
	print("SKYPORT_GAME_STARTED")
	shell = MarginContainer.new(); shell.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	for edge in ["left","right","top","bottom"]: shell.add_theme_constant_override("margin_"+edge,16)
	add_child(shell)
	var root = VBoxContainer.new(); shell.add_child(root)
	var header = HBoxContainer.new(); root.add_child(header)
	var brand = VBoxContainer.new(); brand.size_flags_horizontal = Control.SIZE_EXPAND_FILL; header.add_child(brand)
	brand.add_child(label("SKYPORT",32,INK,true)); brand.add_child(label("COASTAL INTERNATIONAL",12,TEAL,true))
	clock_label = label("",19,MUTED,true); header.add_child(clock_label)
	cash_label = label("",25,INK,true); cash_label.custom_minimum_size.x = 120; header.add_child(cash_label)
	rep_label = label("",20,TEAL,true); rep_label.custom_minimum_size.x = 100; header.add_child(rep_label)
	header.add_child(button("UPGRADES",func(): show_upgrades()))
	contracts_button = button("CONTRACTS",func(): show_contracts()); header.add_child(contracts_button)
	speed_button = button("1×",func(): cycle_speed()); speed_button.custom_minimum_size.x = 62; header.add_child(speed_button)
	header.add_child(button("Ⅱ",func(): show_pause()))
	var main = HBoxContainer.new(); main.size_flags_vertical = Control.SIZE_EXPAND_FILL; root.add_child(main)
	var left = VBoxContainer.new(); left.size_flags_horizontal = Control.SIZE_EXPAND_FILL; main.add_child(left)
	var map_panel = panel(Color("102b39")); map_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL; left.add_child(map_panel)
	map_panel.add_theme_stylebox_override("panel",style(Color("102b39"),Color("294653"),18,0))
	var map_layout = VBoxContainer.new(); map_panel.add_child(map_layout)
	var map_header = HBoxContainer.new(); map_header.add_theme_constant_override("separation",12); map_layout.add_child(map_header)
	var live = label("   ●  LIVE AIRFIELD",16,TEAL,true); live.size_flags_horizontal = Control.SIZE_EXPAND_FILL; map_header.add_child(live)
	runway_label = label("",15,AMBER,true); map_header.add_child(runway_label)
	map_header.add_child(button("DUSK / NIGHT",func(): night = not night; world.night = night; _save_settings()))
	world = MapView.new(); world.sim = sim; world.night = night; world.reduced_motion = reduced_motion
	world.custom_minimum_size = Vector2(400,300)
	world.size_flags_vertical = Control.SIZE_EXPAND_FILL
	map_layout.add_child(world)
	world.flight_tapped.connect(func(id): select_flight(id))
	world.gate_tapped.connect(func(index):
		if index >= sim.gates:
			show_upgrades()
		else:
			sim.selected_gate = index
			var owner = sim.gate_owner(index)
			if owner != -1: sim.selected_id = owner
			_update_ui(true))
	var dispatch = panel(); left.add_child(dispatch)
	var dispatch_row = HBoxContainer.new(); dispatch.add_child(dispatch_row)
	var dispatch_copy = VBoxContainer.new(); dispatch_copy.size_flags_horizontal = Control.SIZE_EXPAND_FILL; dispatch_row.add_child(dispatch_copy)
	dispatch_title = label("SELECT AN INBOUND FLIGHT",22,INK,true); dispatch_copy.add_child(dispatch_title)
	dispatch_copy.add_child(label("Tap a stand to assign it. The runway is safety-interlocked.",14,MUTED))
	dispatch_button = button("AWAITING TRAFFIC",dispatch_selected,true); dispatch_button.custom_minimum_size.x = 240; dispatch_row.add_child(dispatch_button)
	var side = panel(); side.custom_minimum_size.x = 320; main.add_child(side)
	var side_v = VBoxContainer.new(); side.add_child(side_v)
	side_v.add_child(label("FLIGHT STRIP BOARD",21,INK,true))
	side_v.add_child(label("Tap a flight to take control",14,MUTED))
	var scroll = ScrollContainer.new(); scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	scroll.custom_minimum_size.y = 170; scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL; side_v.add_child(scroll)
	flights_box = VBoxContainer.new(); flights_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL; scroll.add_child(flights_box)
	var separator = HSeparator.new(); side_v.add_child(separator)
	details_box = VBoxContainer.new(); side_v.add_child(details_box)
	status_label = label("Tower online. First arrival approaching. Tap HOW TO PLAY in the pause menu for help.",15,MUTED)
	status_label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS; root.add_child(status_label)
	flight_signature = ""; detail_signature = ""; _update_ui(true)
	has_save = true
	if fresh and "--showcase" not in OS.get_cmdline_user_args(): show_help()

func _process(delta: float) -> void:
	if not is_playing or background_suspended: return
	if not is_instance_valid(overlay): sim.tick(minf(delta,0.1)*speed)
	auto_save_clock += delta
	if auto_save_clock >= 12.0:
		auto_save_clock = 0.0
		sim.save_game()
	ui_clock += delta
	if ui_clock > .25:
		ui_clock = 0.0
		_update_ui()
	if sim.shift_over and not show_end and not is_instance_valid(overlay):
		show_end = true; show_summary()

func _update_ui(force: bool = false) -> void:
	if not is_playing or not is_instance_valid(cash_label): return
	cash_label.text = "$" + format_money(sim.cash)
	rep_label.text = "★ " + str(int(sim.reputation)) + "% REP"
	rep_label.add_theme_color_override("font_color",TEAL if sim.reputation>=80 else AMBER)
	var minutes = 360 + int(sim.elapsed * 0.5)
	clock_label.text = "DAY %02d   /   %02d:%02d" % [sim.day,minutes/60,minutes%60]
	runway_label.text = "RWY 09  /  " + sim.runway_name() + "   "
	var sig = ""
	for f in sim.active_flights(): sig += str(f.id) + str(f.state)
	sig += str(sim.selected_id)
	if sig != flight_signature or force:
		flight_signature = sig
		for node in flights_box.get_children(): flights_box.remove_child(node); node.queue_free()
		list_labels.clear()
		if sim.active_flights().is_empty(): flights_box.add_child(paragraph("No active flights.\nNext aircraft is approaching the sector.",16))
		for f in sim.active_flights():
			var id = int(f.id)
			var b = button("",func(): select_flight(id))
			b.alignment = HORIZONTAL_ALIGNMENT_LEFT
			b.custom_minimum_size.y = 70
			b.add_theme_font_override("font",DISPLAY)
			b.add_theme_font_size_override("font_size",18)
			if id == sim.selected_id: b.add_theme_stylebox_override("normal",style(Color("194050"),TEAL,12,10))
			flights_box.add_child(b); list_labels[id] = b
	for id in list_labels:
		var f = sim.flight(id)
		if f.is_empty(): continue
		var timing = (" • HOLD " + str(ceili(float(f.patience))) + "s") if f.state == "holding" else ""
		list_labels[id].text = str(f.code) + "  /  " + str(f.city) + "\n" + state_title(f) + timing
	var selected = sim.flight(sim.selected_id)
	var detail_sig = str(sim.selected_id) + str(selected.get("state","")) + str(sim.fleet)
	for key in AirportSimulation.SERVICE_NAMES:
		detail_sig += str(sim.service_busy(key))
		if not selected.is_empty(): detail_sig += str(signf(float(selected.services[key])))
	if detail_sig != detail_signature or force:
		detail_signature = detail_sig
		_build_details(selected)
	for key in service_buttons:
		var remaining = float(selected.services.get(key,0))
		service_buttons[key].text = ("✓  " + key.to_upper() + " COMPLETE") if remaining<0 else (("◷  " + key.to_upper() + "  " + str(ceili(remaining)) + "s") if remaining>0 else ("+  DISPATCH " + key.to_upper()))
	if selected.is_empty() or selected.state in ["departed","diverted"]:
		dispatch_title.text = "SELECT A FLIGHT TO TAKE CONTROL"
		dispatch_button.text = "AWAITING SELECTION"; dispatch_button.disabled = true
	elif selected.state == "holding":
		var gate = sim.selected_gate
		if gate<0 or gate>=sim.gates or sim.gate_owner(gate)!=-1: gate = sim.first_free_gate()
		dispatch_title.text = str(selected.code) + "  →  " + ("STAND A"+str(gate+1) if gate>=0 else "NO FREE STAND")
		dispatch_button.text = "CLEAR TO LAND  ↓"
		dispatch_button.disabled = sim.runway_id!=-1 or gate==-1
	elif selected.state == "ready":
		dispatch_title.text = str(selected.code) + "  /  TURNAROUND COMPLETE"
		dispatch_button.text = "CLEAR DEPARTURE  ↗"; dispatch_button.disabled = sim.runway_id!=-1
	else:
		dispatch_title.text = str(selected.code) + "  /  " + state_title(selected)
		dispatch_button.text = "DISPATCH ALL CREWS" if selected.state=="gate" else "MOVEMENT IN PROGRESS"
		dispatch_button.disabled = selected.state!="gate"
	var available = 0
	for i in range(3):
		if i not in sim.contracts_claimed and sim.contract_progress(i)>=sim.contract_goal(i): available+=1
	contracts_button.text = "CONTRACTS" + (" • " + str(available) if available>0 else "")

func _build_details(f: Dictionary) -> void:
	for n in details_box.get_children(): details_box.remove_child(n); n.queue_free()
	service_buttons.clear()
	if f.is_empty() or f.state in ["departed","diverted"]:
		details_box.add_child(label("GROUND SERVICES",18,TEAL,true))
		details_box.add_child(paragraph("Select an aircraft to view its turnaround. Each flight needs fuel, baggage and catering before takeoff.",16))
		return
	details_box.add_child(label(str(f.code) + "   " + str(f.model) + "   /   " + str(f.pax) + " PAX",21,INK,true))
	details_box.add_child(label("STAND " + ("A"+str(int(f.gate)+1) if int(f.gate)>=0 else "UNASSIGNED") + "  •  BASE $"+str(f.reward),14,MUTED))
	if f.state == "gate":
		for key in AirportSimulation.SERVICE_NAMES:
			var service = str(key)
			var b = button("",func(): sim.start_service(sim.selected_id,service); _update_ui(true))
			b.alignment = HORIZONTAL_ALIGNMENT_LEFT
			b.disabled = float(f.services[key])!=0.0 or sim.service_busy(key)>=sim.service_capacity()
			details_box.add_child(b); service_buttons[key] = b
	elif f.state == "holding":
		details_box.add_child(paragraph("Select a free stand on the airfield, then clear this aircraft to land. Holding patience is limited.",16))
	elif f.state == "ready":
		details_box.add_child(paragraph("All services complete. Clear departure when the runway is free to collect turnaround revenue.",16,TEAL))
	else:
		details_box.add_child(paragraph("Tower clearance active. Runway and taxi route are protected until this movement completes.",16))

func state_title(f: Dictionary) -> String:
	match str(f.state):
		"holding": return "INBOUND / HOLDING"
		"landing": return "ON FINAL APPROACH"
		"taxi_in": return "TAXI TO STAND A" + str(int(f.gate)+1)
		"gate": return "GROUND SERVICES" + (" • DELAYED" if f.late else "")
		"ready": return "READY FOR DEPARTURE"
		"taxi_out": return "TAXI TO RUNWAY"
		"takeoff": return "TAKEOFF ROLL"
	return str(f.state).to_upper()

func select_flight(id: int) -> void:
	sim.selected_id = id
	var f = sim.flight(id)
	if not f.is_empty() and int(f.gate)>=0: sim.selected_gate = int(f.gate)
	_update_ui(true)

func dispatch_selected() -> void:
	var f = sim.flight(sim.selected_id)
	if f.is_empty(): return
	match str(f.state):
		"holding":
			var gate = sim.selected_gate
			if gate<0 or sim.gate_owner(gate)!=-1: gate = -1
			sim.clear_to_land(sim.selected_id,gate)
		"gate": sim.service_all(sim.selected_id)
		"ready": sim.clear_departure(sim.selected_id)
	print("SKYPORT_ACTION ",str(f.state))
	_update_ui(true)

func cycle_speed() -> void:
	speed = 2.0 if speed==1.0 else (3.0 if speed==2.0 else 1.0)
	speed_button.text = str(int(speed))+"×"

func format_money(amount: int) -> String:
	var raw = str(absi(amount)); var result = ""
	for i in range(raw.length()):
		if i>0 and (raw.length()-i)%3==0: result+=","
		result+=raw[i]
	return ("−" if amount<0 else "")+result

func _on_event(message: String, kind: String) -> void:
	print("SKYPORT_EVENT ",message)
	if is_instance_valid(status_label) and is_playing:
		status_label.text = ("!  " if kind=="warning" else "●  ") + message
		status_label.add_theme_color_override("font_color",AMBER if kind=="warning" else TEAL)

func _click_sound() -> void:
	if sound_on and is_instance_valid(sound): sound.play()

func modal(title: String, subtitle: String = "") -> VBoxContainer:
	if is_instance_valid(overlay): remove_child(overlay); overlay.queue_free()
	overlay = ColorRect.new(); overlay.color = Color(0.015,0.035,0.06,.86)
	overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); add_child(overlay)
	var center = CenterContainer.new(); center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); overlay.add_child(center)
	var card = panel(); card.custom_minimum_size.x = 640; center.add_child(card)
	var scroll = ScrollContainer.new(); scroll.custom_minimum_size = Vector2(600,minf(650,size.y-70))
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED; card.add_child(scroll)
	var v = VBoxContainer.new(); v.size_flags_horizontal = Control.SIZE_EXPAND_FILL; v.add_theme_constant_override("separation",16); scroll.add_child(v)
	var heading = HBoxContainer.new(); v.add_child(heading)
	var t = label(title,32,INK,true); t.size_flags_horizontal = Control.SIZE_EXPAND_FILL; heading.add_child(t)
	heading.add_child(button("×",close_modal))
	if not subtitle.is_empty(): v.add_child(paragraph(subtitle,17))
	return v

func close_modal() -> void:
	if sim.shift_over: show_end = false
	if is_instance_valid(overlay): remove_child(overlay); overlay.queue_free()
	overlay = null
	if is_playing: _update_ui(true)

func show_help() -> void:
	var v = modal("WELCOME TO GROUND CONTROL", "Your job: turn every arrival into a safe, profitable departure.")
	for item in [
		["01   CLEAR TO LAND", "Select an inbound flight in the flight strip board. Tap a free stand, then CLEAR TO LAND. The runway allows only one movement at a time."],
		["02   DISPATCH GROUND CREWS", "When the aircraft parks, dispatch fuel, baggage and catering from its service panel—or tap DISPATCH ALL CREWS. Each crew can serve one aircraft at a time."],
		["03   CLEAR DEPARTURE", "When all services finish, select the flight and clear departure. Revenue arrives only after takeoff. Long holds cause diversions; slow ground handling reduces revenue."],
		["04   BUILD YOUR AIRPORT", "Complete shifts and claim contracts to fund new stands, extra crews and terminal upgrades. Larger aircraft arrive from day 3. Use 1× / 2× / 3× to change the pace."]]:
		v.add_child(label(item[0],22,TEAL,true)); v.add_child(paragraph(item[1],18))
	v.add_child(paragraph("Progress saves every 12 seconds, when paused and when the app goes to the background. The simulation pauses while you are away. No offline penalties.",16))
	v.add_child(button("READY FOR CLEARANCE  →",close_modal,true))

func show_pause() -> void:
	sim.save_game()
	var v = modal("SHIFT PAUSED", "Your airport is safe. The simulation is paused while menus are open.")
	v.add_child(button("RESUME OPERATIONS",close_modal,true))
	v.add_child(button("HOW TO PLAY",show_help))
	v.add_child(button("AIRPORT ACCOUNTS",show_accounts))
	v.add_child(button("SETTINGS",show_settings))
	v.add_child(button("SAVE & RETURN TO TITLE",func(): sim.save_game(); has_save = true; show_title()))

func show_upgrades() -> void:
	var v = modal("DEVELOP YOUR AIRPORT", "Spend turnaround revenue to expand capacity. Available: $"+format_money(sim.cash))
	var upgrades = [
		["gate","NEW AIRCRAFT STAND", str(sim.gates)+" / 6 stands operational. One dedicated stand for each aircraft."],
		["fleet","GROUND SERVICE FLEET", "Level "+str(sim.fleet)+" / 3. Adds a crew for each service and makes handling faster."],
		["terminal","TERMINAL EXPERIENCE", "Level "+str(sim.terminal)+" / 4. Adds 15% of base turnaround revenue per level."],
		["runway","AIRFIELD EFFICIENCY", "Level "+str(sim.runway_level)+" / 3. Faster runway movements; safety interlocks stay active."]]
	for item in upgrades:
		var kind = str(item[0])
		v.add_child(label(item[1],23,TEAL,true)); v.add_child(paragraph(item[2],17))
		var cost = sim.upgrade_cost(kind)
		var b = button("FULLY DEVELOPED" if sim.upgrade_maxed(kind) else "UPGRADE  /  $"+format_money(cost),func():
			if sim.buy_upgrade(kind): sim.save_game()
			show_upgrades())
		b.disabled = sim.upgrade_maxed(kind) or sim.cash<cost
		v.add_child(b)

func show_contracts() -> void:
	var v = modal("OPERATIONS CONTRACTS", "Three goals per shift. Claim each reward once. Unclaimed rewards reset next shift.")
	var names = ["THE PERFECT TURNAROUND","PASSENGER CONNECTIONS","A TRUSTED DESTINATION"]
	var descriptions = ["Complete 3 departures this shift.","Serve 600 passengers this shift.","Reach 96% airport reputation."]
	for i in range(3):
		var index = i
		v.add_child(label(names[i],24,TEAL,true)); v.add_child(paragraph(descriptions[i]))
		v.add_child(label(str(mini(sim.contract_progress(i),sim.contract_goal(i)))+" / "+str(sim.contract_goal(i)),22,INK,true))
		var b = button("CLAIMED" if i in sim.contracts_claimed else "CLAIM  $"+str([250,400,300][i]),func(): sim.claim_contract(index); sim.save_game(); show_contracts(),true)
		b.disabled = i in sim.contracts_claimed or sim.contract_progress(i)<sim.contract_goal(i); v.add_child(b)

func show_summary() -> void:
	sim.save_game()
	var v = modal("SHIFT %02d  /  COMPLETE" % sim.day, "Excellent work, controller." if sim.completed>=sim.target_completed() else "Some aircraft diverted. Expand your crews and try a smoother shift.")
	v.add_child(label(str(sim.completed)+" DEPARTURES   /   "+str(sim.served)+" PASSENGERS",32,TEAL,true))
	v.add_child(label("TURNAROUND REVENUE   $"+format_money(sim.earned),25,INK,true))
	v.add_child(paragraph("Diversions: "+str(sim.diverted)+"     Airport reputation: "+str(int(sim.reputation))+"%\nOperating costs are charged when the next shift begins. Claim your available contracts first.",18))
	v.add_child(button("CLAIM CONTRACTS",show_contracts))
	v.add_child(button("OPEN DAY "+str(sim.day+1)+"  →",func():
		sim.next_day(); show_end = false; close_modal(); sim.save_game(),true))
	v.add_child(button("SAVE & TITLE",func(): sim.save_game(); show_title()))

func show_accounts() -> void:
	var v = modal("AIRPORT ACCOUNTS", "Cash balance: $"+format_money(sim.cash)+"   /   Lifetime departures: "+str(sim.total_completed))
	v.add_child(label("LIFETIME PASSENGERS   "+str(sim.total_passengers),23,TEAL,true))
	if sim.ledger.is_empty(): v.add_child(paragraph("No transactions yet. Complete your first turnaround."))
	for entry in sim.ledger:
		v.add_child(label(("+$" if int(entry.amount)>=0 else "−$")+format_money(absi(int(entry.amount)))+"   /   "+str(entry.reason),18,TEAL if int(entry.amount)>=0 else AMBER))

func show_settings() -> void:
	var v = modal("FLIGHT DECK SETTINGS", "Offline by design. No accounts, advertising, analytics, or in-app purchases.")
	v.add_child(button("UI SOUND: "+("ON" if sound_on else "OFF"),func(): sound_on=not sound_on; _save_settings(); show_settings()))
	v.add_child(button("REDUCED MOTION: "+("ON" if reduced_motion else "OFF"),func():
		reduced_motion=not reduced_motion
		if is_instance_valid(world): world.reduced_motion=reduced_motion
		_save_settings(); show_settings()))
	v.add_child(button("AIRFIELD THEME: "+("NIGHT" if night else "DUSK"),func():
		night=not night
		if is_instance_valid(world): world.night=night
		_save_settings(); show_settings()))
	v.add_child(paragraph("SKYPORT v1.0.0\nAn original airport operations game made with Godot 4.5.1 (MIT). Font: Barlow / Barlow Condensed (SIL OFL). Title illustration: AI-generated original artwork. Airfield, aircraft and ground vehicles: original procedural graphics. Not affiliated with Arrivals or any airline.",17))
	v.add_child(button("ENGINE & FONT LICENSES",func():
		var credits = modal("OPEN-SOURCE LICENSES")
		credits.add_child(paragraph(FileAccess.get_file_as_string("res://assets/ENGINE-LICENSE.txt"),15))
		credits.add_child(paragraph(FileAccess.get_file_as_string("res://assets/FONT-LICENSE.txt"),15))))

func confirm_reset() -> void:
	var v = modal("START A NEW AIRPORT?", "This replaces the current airport on this device. Your existing progress cannot be recovered from inside the game.")
	v.add_child(button("KEEP MY AIRPORT",close_modal,true))
	v.add_child(button("REPLACE & START NEW",func(): sim.reset_game(); sim.save_game(); _start_game(true)))

func _save_settings() -> void:
	var f = FileAccess.open(SETTINGS_PATH,FileAccess.WRITE)
	if f: f.store_string(JSON.stringify({"sound": sound_on,"motion": reduced_motion,"night": night}))

func _load_settings() -> void:
	if not FileAccess.file_exists(SETTINGS_PATH): return
	var data = JSON.parse_string(FileAccess.get_file_as_string(SETTINGS_PATH))
	if data is Dictionary:
		sound_on = bool(data.get("sound",true)); reduced_motion = bool(data.get("motion",false)); night = bool(data.get("night",false))

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_PAUSED or what == NOTIFICATION_APPLICATION_FOCUS_OUT:
		background_suspended = true
		if is_playing: sim.save_game()
	elif what == NOTIFICATION_APPLICATION_RESUMED or what == NOTIFICATION_APPLICATION_FOCUS_IN:
		background_suspended = false
	elif what == NOTIFICATION_WM_GO_BACK_REQUEST or what == NOTIFICATION_WM_CLOSE_REQUEST:
		if is_instance_valid(overlay): close_modal()
		elif is_playing: show_pause()
		else: get_tree().quit()

func _showcase() -> void:
	sim.reset_game(); sim.cash=7240; sim.day=3; sim.reputation=96; sim.gates=4
	sim.elapsed=420; sim.next_spawn=28
	for i in range(5): sim.spawn_flight()
	for i in range(3):
		var f = sim.flights[i]
		f.gate=i; f.state="gate"; f.progress=0; f.services={"fuel":-1.0,"bags":-1.0,"catering":-1.0}
	sim.flights[0].state="ready"
	sim.flights[1].services={"fuel":8.0,"bags":12.0,"catering":9.0}
	sim.flights[2].services={"fuel":0.0,"bags":0.0,"catering":0.0}
	sim.clear_to_land(int(sim.flights[3].id),3)
	sim.flights[3].progress=.45
	sim.selected_id=int(sim.flights[1].id); sim.selected_gate=1
	speed=1; _update_ui(true)
