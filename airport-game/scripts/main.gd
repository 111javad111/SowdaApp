extends Control
const Sim = preload("res://scripts/simulation.gd")
const MapView = preload("res://scripts/airport_3d.gd")
const REGULAR = preload("res://assets/Vazirmatn-Regular.ttf")
const DISPLAY = preload("res://assets/Vazirmatn-Bold.ttf")
const BG = Color("0a1c2b")
const PANEL = Color("132e40")
const INK = Color("edf3ef")
const MUTED = Color("a6bcc4")
const TEAL = Color("67e1c2")
const AMBER = Color("f5c780")
const SETTINGS_PATH = "user://settings.json"
const SERVICES = {"fuel":"سوخت", "bags":"بار و چمدان", "catering":"پذیرایی"}
var sim = Sim.new()
var world: Control
var shell: Control
var overlay: Control
var cash_label: Label
var rep_label: Label
var clock_label: Label
var runway_label: Label
var passenger_label: Label
var status_label: Label
var flights_box: VBoxContainer
var details_box: VBoxContainer
var dispatch_title: Label
var dispatch_button: Button
var speed_button: Button
var auto_button: Button
var contracts_button: Button
var service_buttons: Dictionary = {}
var list_labels: Dictionary = {}
var flight_signature: String = ""
var detail_signature: String = ""
var speed: float = 1.0
var is_playing: bool = false
var show_end: bool = false
var has_save: bool = false
var night: bool = false
var sound_on: bool = true
var reduced_motion: bool = false
var high_quality: bool = true
var background_suspended: bool = false
var auto_save_clock: float = 0.0
var ui_clock: float = 0.0
var walk_parent: Node
var walk_index: int = 0
var sound: AudioStreamPlayer

func fa(value) -> String:
	var s = str(value)
	for i in range(10): s=s.replace(str(i),"۰۱۲۳۴۵۶۷۸۹"[i])
	return s

func _ready() -> void:
	layout_direction = Control.LAYOUT_DIRECTION_RTL
	get_tree().auto_accept_quit=false; get_tree().quit_on_go_back=false
	Engine.max_fps=45
	RenderingServer.set_default_clear_color(BG)
	var t = Theme.new(); t.default_font=REGULAR; t.default_font_size=17
	t.set_color("font_color","Label",INK); t.set_color("font_color","Button",INK)
	t.set_color("font_hover_color","Button",TEAL); t.set_color("font_disabled_color","Button",Color("6d8997"))
	for item in [["normal",PANEL],["hover",Color("235067")],["pressed",Color("316273")],["disabled",Color("132635")]]:
		t.set_stylebox(item[0],"Button",style(item[1]))
	t.set_stylebox("focus","Button",style(Color(0,0,0,0),TEAL))
	t.set_constant("separation","VBoxContainer",10); t.set_constant("separation","HBoxContainer",10)
	self.theme=t
	_load_settings(); sim.event.connect(_on_event)
	has_save=sim.load_game()
	if not has_save: sim.auto_ops=true
	print("SKYPORT_SAVE_LOADED=",str(has_save).to_lower())
	show_title()
	if "--showcase" in OS.get_cmdline_user_args():
		_start_game(false); _showcase()
		if "--capture" in OS.get_cmdline_user_args():
			await get_tree().create_timer(3.0).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-gameplay.png")
			world.view_zone(1)
			await get_tree().create_timer(1.0).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-arrivals.png")
			world.view_zone(2)
			await get_tree().create_timer(.5).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-city-queues.png")
			world.enter_walk()
			await get_tree().create_timer(1.5).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-first-person.png")
			world.walk_position=Vector2(-61,-64); world.look_yaw=0; world.look_pitch=-.06
			await get_tree().create_timer(.6).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-queue-eye-level.png")
			world.walk_position=Vector2(-61,-73); world.look_yaw=PI; world.look_pitch=-.07
			await get_tree().create_timer(.6).timeout
			get_viewport().get_texture().get_image().save_png("user://skyport-queue-portraits.png")
			world.exit_walk()
			print("SKYPORT_CAPTURE=",OS.get_user_data_dir())
			get_tree().quit()

func style(color: Color, border: Color = Color("315263")) -> StyleBoxFlat:
	var s=StyleBoxFlat.new(); s.bg_color=color; s.border_color=border; s.set_border_width_all(1); s.set_corner_radius_all(14)
	s.content_margin_left=14; s.content_margin_right=14; s.content_margin_top=12; s.content_margin_bottom=12
	return s

func label(text: String, font_size: int=18, color: Color=INK, bold: bool=false) -> Label:
	var l=Label.new(); l.text=fa(text); l.horizontal_alignment=HORIZONTAL_ALIGNMENT_LEFT
	l.text_direction=Control.TEXT_DIRECTION_RTL
	l.add_theme_font_size_override("font_size",font_size); l.add_theme_color_override("font_color",color)
	if bold: l.add_theme_font_override("font",DISPLAY)
	return l

func paragraph(text: String, font_size: int=17, color: Color=MUTED) -> Label:
	var l=label(text,font_size,color); l.autowrap_mode=TextServer.AUTOWRAP_WORD_SMART
	l.size_flags_horizontal=Control.SIZE_EXPAND_FILL
	return l

func button(text: String, callback: Callable, primary: bool=false, key: String="") -> Button:
	var b=Button.new(); b.text=fa(text); b.text_direction=Control.TEXT_DIRECTION_RTL
	b.custom_minimum_size.y=48; b.mouse_default_cursor_shape=Control.CURSOR_POINTING_HAND
	if primary:
		b.add_theme_stylebox_override("normal",style(TEAL,TEAL)); b.add_theme_stylebox_override("hover",style(TEAL.lightened(.1),TEAL))
		b.add_theme_color_override("font_color",BG); b.add_theme_color_override("font_hover_color",BG); b.add_theme_color_override("font_pressed_color",BG)
	b.pressed.connect(func(): callback.call_deferred())
	if not key.is_empty(): _log_control.call_deferred(b,key)
	return b

func _log_control(b: Control, key: String) -> void:
	await get_tree().process_frame
	await get_tree().process_frame
	if is_instance_valid(b) and b.is_inside_tree():
		var pos=b.get_global_rect().get_center()
		var screen=get_viewport().get_screen_transform()*pos
		print("SKYPORT_CONTROL ",key," ",roundi(screen.x)," ",roundi(screen.y))

func panel() -> PanelContainer:
	var p=PanelContainer.new(); p.add_theme_stylebox_override("panel",style(PANEL)); return p

func clear_shell() -> void:
	if is_instance_valid(world) and world.first_person: world.exit_walk()
	if is_instance_valid(overlay): overlay.queue_free()
	overlay=null
	if is_instance_valid(shell): remove_child(shell); shell.queue_free()

func show_title() -> void:
	clear_shell(); is_playing=false
	shell=Control.new(); shell.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); add_child(shell)
	var cover=TextureRect.new(); cover.texture=preload("res://assets/airport_cover.jpg")
	cover.expand_mode=TextureRect.EXPAND_IGNORE_SIZE; cover.stretch_mode=TextureRect.STRETCH_KEEP_ASPECT_COVERED
	cover.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); shell.add_child(cover)
	var shade=ColorRect.new(); shade.color=Color(.015,.04,.075,.76); shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); shell.add_child(shade)
	var margin=MarginContainer.new(); margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	for edge in ["left","right","top","bottom"]: margin.add_theme_constant_override("margin_"+edge,55)
	shell.add_child(margin)
	var v=VBoxContainer.new(); margin.add_child(v)
	v.add_child(label("اسکای‌پورت | شهر فرودگاهی سه‌بعدی",23,TEAL,true))
	var spacer=Control.new(); spacer.size_flags_vertical=Control.SIZE_EXPAND_FILL; v.add_child(spacer)
	v.add_child(label("از آسمان\nتا قلب شهر",68,INK,true))
	v.add_child(label("هر پرواز یک داستان؛ هر مسافر یک مقصد",25))
	v.add_child(label("فرود خودکار  •  مسافر و گذرنامه  •  چمدان و حمل‌ونقل",19,TEAL))
	var actions=HBoxContainer.new(); v.add_child(actions)
	var play=button("ادامهٔ فرودگاه" if has_save else "فرودگاهت را بساز",func(): _start_game(not has_save),true,"start")
	play.custom_minimum_size=Vector2(270,62); actions.add_child(play)
	actions.add_child(button("راهنمای بازی",show_help)); actions.add_child(button("تنظیمات",show_settings))
	if has_save: actions.add_child(button("شروع دوباره",confirm_reset))
	v.add_child(label("نسخهٔ ۲.۲ | کاملاً آفلاین • بدون تبلیغات • فونت وزیرمتن",16,MUTED))

func _start_game(fresh: bool) -> void:
	clear_shell()
	if fresh: sim.reset_game(); sim.auto_ops=true
	is_playing=true; show_end=false; speed=1
	print("SKYPORT_GAME_STARTED")
	shell=MarginContainer.new(); shell.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	for edge in ["left","right","top","bottom"]: shell.add_theme_constant_override("margin_"+edge,12)
	add_child(shell)
	var root=VBoxContainer.new(); shell.add_child(root)
	var header=HBoxContainer.new(); root.add_child(header)
	var brand=VBoxContainer.new(); brand.size_flags_horizontal=Control.SIZE_EXPAND_FILL; header.add_child(brand)
	brand.add_child(label("اسکای‌پورت",26,INK,true)); clock_label=label("",14,TEAL); brand.add_child(clock_label)
	cash_label=label("",21,INK,true); header.add_child(cash_label)
	rep_label=label("",16,TEAL); header.add_child(rep_label)
	header.add_child(button("توسعه",show_upgrades,false,"upgrades"))
	contracts_button=button("مرحله‌ها",show_contracts); header.add_child(contracts_button)
	auto_button=button("",func(): sim.auto_ops=not sim.auto_ops; _update_ui(true),false,"auto"); header.add_child(auto_button)
	speed_button=button("۱×",cycle_speed,false,"speed"); header.add_child(speed_button)
	header.add_child(button("توقف",show_pause,false,"pause"))
	var main=HBoxContainer.new(); main.size_flags_vertical=Control.SIZE_EXPAND_FILL; root.add_child(main)
	# First RTL child is the operations board on the right, the 3D world stays on the left.
	var side=panel(); side.custom_minimum_size.x=300; main.add_child(side)
	var side_v=VBoxContainer.new(); side.add_child(side_v)
	side_v.add_child(label("تابلوی پروازها",22,INK,true)); side_v.add_child(label("برای مدیریت، پرواز را لمس کن",14,MUTED))
	var scroll=ScrollContainer.new(); scroll.horizontal_scroll_mode=ScrollContainer.SCROLL_MODE_DISABLED
	scroll.custom_minimum_size.y=130; scroll.size_flags_vertical=Control.SIZE_EXPAND_FILL; side_v.add_child(scroll)
	flights_box=VBoxContainer.new(); flights_box.size_flags_horizontal=Control.SIZE_EXPAND_FILL; scroll.add_child(flights_box)
	side_v.add_child(HSeparator.new()); details_box=VBoxContainer.new(); side_v.add_child(details_box)
	var left=VBoxContainer.new(); left.size_flags_horizontal=Control.SIZE_EXPAND_FILL; main.add_child(left)
	var navigation=HBoxContainer.new(); left.add_child(navigation)
	navigation.add_child(button("قدم‌زدن",func(): world.enter_walk(),true,"walk"))
	for entry in [["نمای فرودگاه",0,"world"],["سالن ورود",1,"arrivals"],["حمل‌ونقل",2,"transport"],["باندها",3,"runways"]]:
		var index=int(entry[1]); navigation.add_child(button(entry[0],func(): world.view_zone(index),false,entry[2]))
	navigation.add_child(button("+",func(): world.zoom=maxf(30,world.zoom-12)))
	navigation.add_child(button("−",func(): world.zoom=minf(220,world.zoom+12)))
	navigation.add_child(button("چرخش",func(): world.yaw+=PI/6))
	navigation.add_child(button("شب / روز",func(): night=not night; world.night=night; _save_settings()))
	world=MapView.new(); world.sim=sim; world.high_quality=high_quality; world.night=night; world.reduced_motion=reduced_motion
	world.custom_minimum_size=Vector2(400,270); world.size_flags_vertical=Control.SIZE_EXPAND_FILL; left.add_child(world)
	world.walk_changed.connect(_walk_changed)
	world.flight_tapped.connect(select_flight)
	world.gate_tapped.connect(func(index):
		if index>=sim.gates: show_upgrades()
		else:
			sim.selected_gate=index
			var owner=sim.gate_owner(index)
			if owner!=-1: sim.selected_id=owner
			_update_ui(true))
	var info=HBoxContainer.new(); left.add_child(info)
	runway_label=label("",14,AMBER); info.add_child(runway_label)
	passenger_label=label("",14,TEAL); passenger_label.size_flags_horizontal=Control.SIZE_EXPAND_FILL; info.add_child(passenger_label)
	var dispatch=panel(); left.add_child(dispatch)
	var row=HBoxContainer.new(); dispatch.add_child(row)
	var copy=VBoxContainer.new(); copy.size_flags_horizontal=Control.SIZE_EXPAND_FILL; row.add_child(copy)
	dispatch_title=label("",19,INK,true); copy.add_child(dispatch_title)
	copy.add_child(label("کشیدن: حرکت دوربین • چرخ ماوس یا دو انگشت: بزرگ‌نمایی",13,MUTED))
	dispatch_button=button("",dispatch_selected,true,"dispatch"); dispatch_button.custom_minimum_size.x=210; row.add_child(dispatch_button)
	status_label=label("برج فعال است؛ پروازها خودکار می‌آیند. توسعهٔ فرودگاه در اختیار توست.",14,MUTED)
	status_label.text_overrun_behavior=TextServer.OVERRUN_TRIM_ELLIPSIS; root.add_child(status_label)
	flight_signature=""; detail_signature=""; _update_ui(true); has_save=true
	if fresh and "--showcase" not in OS.get_cmdline_user_args(): show_help()

func _walk_changed(active: bool) -> void:
	if active:
		walk_parent=world.get_parent(); walk_index=world.get_index()
		world.reparent(self); world.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); shell.hide()
	else:
		world.reparent(walk_parent); walk_parent.move_child(world,walk_index)
		world.set_anchors_and_offsets_preset(Control.PRESET_TOP_LEFT)
		world.size_flags_vertical=Control.SIZE_EXPAND_FILL
		shell.show()

func _process(delta: float) -> void:
	if is_instance_valid(world): world.walk_paused=background_suspended or is_instance_valid(overlay)
	if not is_playing or background_suspended: return
	if not is_instance_valid(overlay):
		# Small fixed substeps preserve stable services even on slow renderers.
		var remaining=minf(delta,.5)*speed
		while remaining>0:
			var step=minf(remaining,.1); sim.tick(step); remaining-=step
	auto_save_clock+=delta; ui_clock+=delta
	if auto_save_clock>=12: auto_save_clock=0; sim.save_game()
	if ui_clock>.4: ui_clock=0; _update_ui()
	if sim.shift_over and not show_end and not is_instance_valid(overlay): show_end=true; show_summary()

func _update_ui(force: bool=false) -> void:
	if not is_playing or not is_instance_valid(cash_label): return
	cash_label.text=fa(format_money(sim.cash)+" اعتبار")
	rep_label.text=fa("★ "+str(int(sim.reputation))+"٪")
	clock_label.text=fa("روز "+str(sim.day)+" | "+str(Sim.CHAPTERS[sim.chapter()-1]))
	runway_label.text=fa("باند فعال: "+str(sim.runways)+" | "+sim.runway_name())
	passenger_label.text=fa("گذرنامه: "+str(sim.passenger_count("passport_queue")+sim.passenger_count("passport"))+"  •  تحویل بار: "+str(sim.passenger_count("baggage_wait")+sim.passenger_count("baggage"))+"  •  صف شهر: "+str(sim.passenger_count("transport_queue"))+"  •  خروج: "+str(sim.passengers_exited))
	auto_button.text="خودکار: روشن" if sim.auto_ops else "خودکار: خاموش"
	var sig=str(sim.selected_id)
	for f in sim.active_flights(): sig+=str(f.id)+str(f.state)
	if sig!=flight_signature or force:
		flight_signature=sig
		for n in flights_box.get_children(): flights_box.remove_child(n); n.queue_free()
		list_labels.clear()
		if sim.active_flights().is_empty(): flights_box.add_child(paragraph("آسمان آرام است؛ پرواز بعدی در راه است.",16))
		for f in sim.active_flights():
			var id=int(f.id)
			var b=button(str(f.city)+" | "+str(f.code)+"\n"+state_title(f),func(): select_flight(id))
			b.alignment=HORIZONTAL_ALIGNMENT_LEFT; b.custom_minimum_size.y=66
			if id==sim.selected_id: b.add_theme_stylebox_override("normal",style(Color("245366"),TEAL))
			flights_box.add_child(b); list_labels[id]=b
	var f=sim.flight(sim.selected_id)
	var detail=str(f)+str(sim.fleet)
	# Rebuild only when service availability changes, not on every countdown tick.
	if not f.is_empty(): detail=str(f.id)+str(f.state)+str(sim.fleet)+str(sim.aircraft_engine)+str(sim.aircraft_cabin)
	for key in SERVICES:
		if not f.is_empty(): detail+=str(signf(float(f.services[key])))+str(sim.service_busy(key))
	if detail!=detail_signature or force: detail_signature=detail; _build_details(f)
	for key in service_buttons:
		var time=float(f.get("services",{}).get(key,0))
		service_buttons[key].text=fa(SERVICES[key]+(" ✓" if time<0 else (" | "+str(ceili(time))+" ثانیه" if time>0 else " | اعزام")))
	if f.is_empty() or f.state in ["departed","diverted"]:
		dispatch_title.text="فرودگاه زنده است؛ توسعه را ادامه بده"
		dispatch_button.text="انتخاب پرواز"; dispatch_button.disabled=true
	else:
		dispatch_title.text=fa(str(f.city)+" | "+state_title(f))
		dispatch_button.text={"holding":"مجوز فرود", "gate":"اعزام همهٔ خدمات", "ready":"مجوز پرواز"}.get(str(f.state),"در حال حرکت")
		dispatch_button.disabled=f.state not in ["holding","gate","ready"] or (f.state in ["holding","ready"] and sim.free_runway()==-1)
	contracts_button.text=fa("مرحلهٔ "+str(sim.chapter()))

func _build_details(f: Dictionary) -> void:
	for n in details_box.get_children(): details_box.remove_child(n); n.queue_free()
	service_buttons.clear()
	if f.is_empty() or f.state in ["departed","diverted"]:
		details_box.add_child(label("از هواپیما تا شهر",20,TEAL,true))
		details_box.add_child(paragraph("مسافرها پیاده می‌شوند، از گذرنامه می‌گذرند، بارشان را می‌گیرند و به شهر می‌روند.",16)); return
	details_box.add_child(label(str(f.model)+" | "+str(f.pax)+" مسافر",19,INK,true))
	details_box.add_child(label("موتور "+str(sim.aircraft_engine)+" • کابین "+str(sim.aircraft_cabin),14,TEAL))
	if f.state=="gate":
		for key in SERVICES:
			var service=str(key)
			var b=button("",func(): sim.start_service(sim.selected_id,service); _update_ui(true))
			b.disabled=float(f.services[key])!=0 or sim.service_busy(key)>=sim.service_capacity()
			details_box.add_child(b); service_buttons[key]=b
	else: details_box.add_child(paragraph("چرخهٔ پرواز و خدمات خودکار است؛ برای کنترل دستی، حالت خودکار را خاموش کن.",15))

func state_title(f: Dictionary) -> String:
	return {"holding":"در انتظار فرود", "landing":"در حال فرود", "taxi_in":"حرکت به جایگاه", "gate":"خدمات و پیاده‌شدن", "ready":"آمادهٔ پرواز", "taxi_out":"حرکت به باند", "takeoff":"در حال برخاست", "departed":"پرواز انجام شد", "diverted":"تغییر مقصد"}.get(str(f.state),"")

func select_flight(id: int) -> void:
	sim.selected_id=id
	var f=sim.flight(id)
	if not f.is_empty() and int(f.gate)>=0: sim.selected_gate=int(f.gate)
	_update_ui(true)

func dispatch_selected() -> void:
	var f=sim.flight(sim.selected_id)
	if f.is_empty(): return
	match str(f.state):
		"holding": sim.clear_to_land(sim.selected_id,sim.selected_gate if sim.selected_gate>=0 and sim.gate_owner(sim.selected_gate)==-1 else -1)
		"gate": sim.service_all(sim.selected_id)
		"ready": sim.clear_departure(sim.selected_id)
	print("SKYPORT_ACTION ",str(f.state)); _update_ui(true)

func cycle_speed() -> void:
	speed=2 if speed==1 else (3 if speed==2 else 1); speed_button.text=fa(str(int(speed))+"×")

func format_money(amount: int) -> String:
	return str(amount)

func _on_event(message: String, kind: String) -> void:
	print("SKYPORT_EVENT ",message)
	if is_instance_valid(status_label) and is_playing:
		status_label.text=fa(message); status_label.add_theme_color_override("font_color",AMBER if kind=="warning" else TEAL)

func modal(title: String, subtitle: String="") -> VBoxContainer:
	if is_instance_valid(overlay): remove_child(overlay); overlay.queue_free()
	overlay=ColorRect.new(); overlay.color=Color(.02,.045,.07,.92)
	overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); add_child(overlay)
	var center=CenterContainer.new(); center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); overlay.add_child(center)
	var card=panel(); card.custom_minimum_size.x=760; center.add_child(card)
	var scroll=ScrollContainer.new(); scroll.custom_minimum_size=Vector2(720,minf(610,size.y-100))
	scroll.horizontal_scroll_mode=ScrollContainer.SCROLL_MODE_DISABLED; card.add_child(scroll)
	var v=VBoxContainer.new(); v.size_flags_horizontal=Control.SIZE_EXPAND_FILL; scroll.add_child(v)
	var row=HBoxContainer.new(); v.add_child(row)
	var t=label(title,26,INK,true); t.size_flags_horizontal=Control.SIZE_EXPAND_FILL; row.add_child(t)
	row.add_child(button("بستن",close_modal,false,"close"))
	if not subtitle.is_empty(): v.add_child(paragraph(subtitle))
	return v

func close_modal() -> void:
	if sim.shift_over: show_end=false
	if is_instance_valid(overlay): remove_child(overlay); overlay.queue_free()
	overlay=null
	if is_playing: _update_ui(true)

func show_help() -> void:
	var v=modal("به شهر فرودگاهی خوش آمدی", "نقش تو مدیر فرودگاه است؛ از باند تا آخرین تاکسی.")
	for item in [["۱ • فرودگاه زنده","در حالت خودکار، هواپیما فرود می‌آید و خدمات و پرواز بعدی انجام می‌شود. حالت دستی هم در نوار بالا هست."],["۲ • سفر مسافر","در نمای سالن ورود، پیاده‌شدن، صف و باجهٔ گذرنامه و تحویل بار را ببین. بدون تخلیهٔ بار، مسافر چمدان نمی‌گیرد."],["۳ • اتصال به شهر","تاکسی و مینی‌بوس فعال‌اند. مترو را از توسعهٔ حمل‌ونقل بساز تا مسیر سوم هم باز شود."],["۴ • توسعه و مرحله‌ها","درآمد پروازها را برای موتور و کابین، ساختمان‌ها، گذرنامه، بار و باند دوم خرج کن. هر شش پرواز یک فصل تازه باز می‌کند."],["۵ • دوربین سه‌بعدی","با کشیدن روی محیط جابه‌جا شو. با دو انگشت یا چرخ ماوس زوم کن؛ دکمه‌های بالای محیط نماهای نزدیک را باز می‌کنند."]]:
		v.add_child(label(item[0],21,TEAL,true)); v.add_child(paragraph(item[1]))
	v.add_child(paragraph("بازی هنگام باز بودن منو یا رفتن به پس‌زمینه متوقف می‌شود و خودکار ذخیره می‌کند."))
	v.add_child(button("شروع مدیریت",close_modal,true,"help_done"))

func show_pause() -> void:
	sim.save_game()
	var v=modal("بازی متوقف است")
	v.add_child(button("ادامهٔ مدیریت",close_modal,true)); v.add_child(button("راهنمای بازی",show_help))
	v.add_child(button("حساب‌های فرودگاه",show_accounts)); v.add_child(button("تنظیمات",show_settings))
	v.add_child(button("ذخیره و بازگشت",func(): sim.save_game(); show_title()))

func show_upgrades(category: String="airport") -> void:
	var v=modal("توسعهٔ فرودگاه",fa("موجودی: "+str(sim.cash)+" اعتبار | ارتقاها روی شبیه‌سازی اثر دارند."))
	var tabs=HBoxContainer.new(); v.add_child(tabs)
	for item in [["باند و جایگاه","airport"],["ساختمان‌ها","building"],["هواپیماها","aircraft"],["حمل‌ونقل","transit"]]:
		var tab=str(item[1]); tabs.add_child(button(item[0],func(): show_upgrades(tab),false,"tab_"+tab))
	var upgrades={
		"airport":[["gate","افزایش جایگاه تا شش هواپیما"],["runway","تجهیزات باند؛ فرود و برخاست سریع‌تر"],["second_runway","باند دوم مستقل؛ دو حرکت هم‌زمان، از روز دوم"],["fleet","ناوگان خدمات؛ گروه‌های بیشتر و سریع‌تر"]],
		"building":[["terminal","ترمینال بلندتر؛ افزایش درآمد هر پرواز"],["passport","باجه‌های بیشتر؛ عبور سریع‌تر از صف گذرنامه"],["baggage","تسمه‌های سریع‌تر؛ تحویل زودتر چمدان"]],
		"aircraft":[["engine","موتور بهتر برای همهٔ هواپیماها؛ کاهش زمان باند"],["cabin","کابین بهتر برای همهٔ هواپیماها؛ افزایش درآمد"]],
		"transit":[["transport","ساخت ایستگاه و خط مترو؛ مسیر سوم خروج مسافر"]]}
	for item in upgrades.get(category,[]):
		var kind=str(item[0]); var cost=sim.upgrade_cost(kind)
		v.add_child(label(Sim.UPGRADE_NAMES[kind],21,TEAL,true)); v.add_child(paragraph(item[1],16))
		var b=button("تکمیل شده" if sim.upgrade_maxed(kind) else "ارتقا • "+str(cost)+" اعتبار",func():
			if sim.buy_upgrade(kind): sim.save_game()
			show_upgrades(category),true,"buy_"+kind)
		b.disabled=sim.upgrade_maxed(kind) or sim.cash<cost or (kind=="second_runway" and sim.day<2 and sim.total_completed<6)
		v.add_child(b)

func show_contracts() -> void:
	var v=modal("مسیر پیشرفت", "هر شش پرواز موفق یک فصل جدید؛ هواپیمای پهن‌پیکر از روز سوم وارد می‌شود.")
	for i in range(5):
		v.add_child(label(("✓ " if sim.chapter()>i+1 else ("● " if sim.chapter()==i+1 else "قفل • "))+Sim.CHAPTERS[i],20,TEAL if sim.chapter()>=i+1 else MUTED,true))
		v.add_child(paragraph("هدف فصل: "+fa((i+1)*6)+" پرواز موفق | پیشرفت: "+fa(sim.total_completed),15))
	v.add_child(label("مأموریت‌های امروز",22,AMBER,true))
	for i in range(3):
		var index=i
		v.add_child(paragraph(["سه پرواز موفق","جابه‌جایی ششصد مسافر","اعتبار فرودگاه ۹۶ درصد"][i]+" | "+fa(sim.contract_progress(i))+" / "+fa(sim.contract_goal(i))))
		var b=button("دریافت شد" if i in sim.contracts_claimed else "دریافت پاداش",func(): sim.claim_contract(index); sim.save_game(); show_contracts(),true)
		b.disabled=i in sim.contracts_claimed or sim.contract_progress(i)<sim.contract_goal(i); v.add_child(b)

func show_summary() -> void:
	sim.save_game()
	var v=modal("پایان روز "+fa(sim.day),"پروازها تمام شدند و مسافران به شهر رسیدند.")
	v.add_child(label("پرواز موفق: "+fa(sim.completed)+" | درآمد: "+fa(sim.earned),23,TEAL,true))
	v.add_child(paragraph("مسافران خارج‌شده: "+fa(sim.passengers_exited)+" | تغییر مقصد: "+fa(sim.diverted)))
	v.add_child(button("مأموریت‌ها و پاداش",show_contracts))
	v.add_child(button("شروع روز بعد",func(): sim.next_day(); show_end=false; close_modal(); sim.save_game(),true))

func show_accounts() -> void:
	var v=modal("حساب‌های فرودگاه","موجودی: "+fa(sim.cash)+" اعتبار")
	v.add_child(paragraph("کل پروازها: "+fa(sim.total_completed)+" | کل مسافران: "+fa(sim.total_passengers)))
	v.add_child(paragraph("تاکسی: "+fa(sim.transport_counts.taxi)+" | مینی‌بوس: "+fa(sim.transport_counts.minibus)+" | اتوبوس: "+fa(sim.transport_counts.bus)+" | مترو: "+fa(sim.transport_counts.metro)))
	for entry in sim.ledger: v.add_child(paragraph(fa(entry.amount)+" • "+str(entry.reason)))

func show_settings() -> void:
	var v=modal("تنظیمات", "بازی آفلاین، بدون حساب، تبلیغ و پرداخت درون‌برنامه‌ای است.")
	v.add_child(button("گرافیک: "+("بالا • سایه و لبهٔ نرم" if high_quality else "سبک • بدون سایه"),func():
		high_quality=not high_quality
		if is_instance_valid(world): world.set_quality(high_quality)
		_save_settings(); show_settings()))
	v.add_child(button("حرکت تزئینی: "+("کم" if reduced_motion else "عادی"),func():
		reduced_motion=not reduced_motion
		if is_instance_valid(world): world.reduced_motion=reduced_motion
		_save_settings(); show_settings()))
	v.add_child(button("نور محیط: "+("شب" if night else "روز"),func():
		night=not night
		if is_instance_valid(world): world.night=night
		_save_settings(); show_settings()))
	v.add_child(paragraph("اسکای‌پورت ۲.۲ • ساخته‌شده با گودو ۴.۵.۱ • فونت وزیرمتن اثر صابر راستی‌کردار. هندسهٔ نرم، متریال اختصاصی و سایهٔ زنده. صف‌ها بر اساس نوبت و ظرفیت واقعی سوار می‌شوند. برای حفظ کارایی، نمایش جمعیت سقف دارد؛ تعداد دقیق مسافران در شبیه‌سازی نگه‌داری می‌شود."))
	v.add_child(button("مجوزهای متن‌باز",func():
		var credits=modal("مجوز موتور و فونت")
		credits.add_child(paragraph(FileAccess.get_file_as_string("res://assets/ENGINE-LICENSE.txt"),14))
		credits.add_child(paragraph(FileAccess.get_file_as_string("res://assets/VAZIRMATN-LICENSE.txt"),14))))

func confirm_reset() -> void:
	var v=modal("فرودگاه تازه بسازیم؟", "پیشرفت فعلی این دستگاه جایگزین می‌شود؛ این کار برگشت ندارد.")
	v.add_child(button("حفظ فرودگاه فعلی",close_modal,true)); v.add_child(button("تأیید و شروع دوباره",func(): _start_game(true); sim.save_game()))

func _save_settings() -> void:
	var f=FileAccess.open(SETTINGS_PATH,FileAccess.WRITE)
	if f: f.store_string(JSON.stringify({"motion":reduced_motion,"night":night,"quality":high_quality}))

func _load_settings() -> void:
	if not FileAccess.file_exists(SETTINGS_PATH): return
	var d=JSON.parse_string(FileAccess.get_file_as_string(SETTINGS_PATH))
	if d is Dictionary: reduced_motion=bool(d.get("motion",false)); night=bool(d.get("night",false)); high_quality=bool(d.get("quality",true))

func _notification(what: int) -> void:
	if what in [NOTIFICATION_APPLICATION_PAUSED,NOTIFICATION_APPLICATION_FOCUS_OUT]:
		background_suspended=true
		if is_instance_valid(world): world.walk_paused=true; world.reset_walk_input()
		if is_playing: sim.save_game()
	elif what in [NOTIFICATION_APPLICATION_RESUMED,NOTIFICATION_APPLICATION_FOCUS_IN]: background_suspended=false
	elif what in [NOTIFICATION_WM_GO_BACK_REQUEST,NOTIFICATION_WM_CLOSE_REQUEST]:
		if is_instance_valid(overlay): close_modal()
		elif is_instance_valid(world) and world.first_person: world.exit_walk()
		elif is_playing: show_pause()
		else: get_tree().quit()

func _showcase() -> void:
	sim.reset_game(); sim.cash=7240; sim.day=3; sim.reputation=96; sim.gates=5
	sim.runways=2; sim.transport_level=2; sim.passport_level=3; sim.terminal=3; sim.next_spawn=50
	for i in range(4): sim.spawn_flight()
	for i in range(3):
		var f=sim.flights[i]; f.gate=i; f.state="gate"
		f.services={"fuel":8.0,"bags":8.0,"catering":-1.0}; sim.create_passengers(f)
	for i in range(sim.passenger_batches.size()):
		var b=sim.passenger_batches[i]; b.time=2.0
		b.stage=["deplane","passport_queue","passport","baggage","curb","transport_queue"][i%6]
		b.duration=7.0
		if b.stage in ["curb","transport_queue"]: b.route=["taxi","minibus","bus","metro"][(i/6)%4]
		if b.stage=="transport_queue": sim.transit.enqueue(b)
	sim.flights[3].state="landing"; sim.flights[3].gate=3; sim.flights[3].progress=.75; sim.runway_id=int(sim.flights[3].id)
	sim.selected_id=int(sim.flights[1].id); _update_ui(true)
