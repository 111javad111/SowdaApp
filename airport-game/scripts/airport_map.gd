extends Control
## Procedural airport art: no downloaded game assets, no per-frame scene allocation.
signal flight_tapped(id: int)
signal gate_tapped(index: int)
var sim: AirportSimulation
var clock: float = 0.0
var night: bool = false
var reduced_motion: bool = false
var font = preload("res://assets/BarlowCondensed-SemiBold.ttf")
var map_scale: float = 1.0
var map_offset = Vector2.ZERO
const GATE_X = [220.0, 345.0, 470.0, 595.0, 720.0, 845.0]
const TEAL = Color("58e7cf")
const AMBER = Color("ffbd75")

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_STOP
	clip_contents = true

func _process(delta: float) -> void:
	clock += delta
	queue_redraw()

func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		var p = (event.position - map_offset) / map_scale
		if sim == null: return
		for f in sim.flights:
			if f.state in ["departed", "diverted"]: continue
			if plane_position(f).distance_to(p) < 36:
				flight_tapped.emit(int(f.id)); accept_event(); return
		for i in range(6):
			if Rect2(GATE_X[i] - 51, 157, 102, 131).has_point(p):
				gate_tapped.emit(i); accept_event(); return

func text_at(pos: Vector2, value: String, size_px: int = 16, color: Color = Color("8dabb9")) -> void:
	draw_string(font, pos, value, HORIZONTAL_ALIGNMENT_LEFT, -1, size_px, color)

func slab(rect: Rect2, color: Color, depth: float = 7.0) -> void:
	draw_rect(Rect2(rect.position + Vector2(0, depth), rect.size), color.darkened(0.38))
	draw_rect(Rect2(rect.position + Vector2(7, 12), rect.size), Color(0, 0, 0, 0.17))
	draw_rect(rect, color)
	draw_line(rect.position, rect.position + Vector2(rect.size.x, 0), color.lightened(0.16), 1.5)

func _draw() -> void:
	if sim == null: return
	draw_rect(Rect2(Vector2.ZERO, size), Color("102d3b") if not night else Color("081d2c"))
	map_scale = minf(size.x / 1000.0, size.y / 630.0)
	map_offset = (size - Vector2(1000, 630) * map_scale) * 0.5
	draw_set_transform(map_offset, 0, Vector2.ONE * map_scale)
	# Island ground and coastal boundary.
	draw_colored_polygon(PackedVector2Array([Vector2(-10,-10), Vector2(1010,-10), Vector2(1010,495), Vector2(855,560), Vector2(300,630), Vector2(-10,630)]), Color("26464a") if not night else Color("19323b"))
	draw_polyline(PackedVector2Array([Vector2(1010,501),Vector2(855,567),Vector2(300,637)]), Color("3c7376"), 4, true)
	for i in range(18):
		var xx = float(i * 67)
		draw_line(Vector2(xx, 586), Vector2(xx + 24, 586), Color(0.4,0.8,0.8,0.07), 1)
	# Apron, peripheral service road, painted vehicle lanes.
	draw_rect(Rect2(105, 130, 835, 185), Color("3a515b") if not night else Color("263c49"))
	draw_line(Vector2(106,147),Vector2(939,147),Color("8d9e9d"),2)
	for x in range(115, 925, 32):
		draw_line(Vector2(x,137),Vector2(x+16,137),Color("b0b7ad"),2)
	# Terminal casts a coherent, long architectural shadow.
	draw_colored_polygon(PackedVector2Array([Vector2(138,65),Vector2(885,65),Vector2(920,157),Vector2(169,157)]),Color(0,0,0,0.18))
	slab(Rect2(140,42,748,72), Color("bfced0") if not night else Color("859baa"),10)
	draw_rect(Rect2(147,96,734,22),Color("184557"))
	for x in range(155, 882, 18):
		draw_rect(Rect2(x,99,11,16), Color("8ce6df") if not night else Color("e4b879"))
	for x in [180,340,500,660,820]:
		slab(Rect2(x,55,42,23),Color("9bafb5"),3)
		for j in range(3): draw_line(Vector2(x+7,60+j*5),Vector2(x+35,60+j*5),Color("718d99"),1)
	text_at(Vector2(424,85), "S K Y P O R T   /   T E R M I N A L  0" + str(sim.terminal), 16, Color("243e50"))
	# Forecourt and trees.
	draw_rect(Rect2(120,10,793,17),Color("1c3341"))
	for x in range(136,908,36):
		draw_line(Vector2(x,18),Vector2(x+16,18),Color("759399"),1)
	for x in range(110,951,58):
		draw_circle(Vector2(x+3,38),10,Color(0,0,0,0.18))
		draw_circle(Vector2(x,34),9,Color("316358"))
		draw_circle(Vector2(x-2,31),5,Color("4d8670"))
	# Tower, radar and hangar.
	slab(Rect2(28,81,56,105),Color("456571"),5)
	slab(Rect2(34,67,44,27),Color("b8c9c9"),5)
	draw_rect(Rect2(39,72,34,14),Color("143c54"))
	draw_line(Vector2(56,67),Vector2(56,43),Color("b0cccb"),3)
	draw_circle(Vector2(56,43),3,AMBER)
	text_at(Vector2(20,211),"TOWER",13)
	# Taxiway runs parallel to runway, with controlled junctions.
	draw_line(Vector2(145,257), Vector2(145,453),Color("263b46"),44,true)
	draw_line(Vector2(145,340), Vector2(895,340),Color("263b46"),44,true)
	draw_dashed_line(Vector2(145,278),Vector2(145,453),Color("e1c578"),2,13)
	draw_dashed_line(Vector2(145,340),Vector2(900,340),Color("e1c578"),2,13)
	text_at(Vector2(500,368),"TAXIWAY A   •   CONTROLLED MOVEMENT",14,Color("91a58e"))
	for x in range(170,916,35):
		draw_circle(Vector2(x,319),2,Color("5196c8"))
		draw_circle(Vector2(x,361),2,Color("5196c8"))
	# Individual stands and jet bridges.
	for i in range(6):
		var x = GATE_X[i]
		var locked = i >= sim.gates
		var owner = sim.gate_owner(i)
		var selected = i == sim.selected_gate
		var color = Color("526778") if locked else (TEAL if owner == -1 else AMBER)
		if selected and not locked:
			draw_rect(Rect2(x-51,158,102,130),Color(0.3,0.9,0.8,0.07))
			draw_rect(Rect2(x-51,158,102,130),TEAL,false,2)
		draw_line(Vector2(x,255), Vector2(x,340),Color("ac9c65") if not locked else Color("4d6064"),1.5)
		draw_line(Vector2(x-40,264),Vector2(x+40,264),color.darkened(.3),1)
		draw_line(Vector2(x-40,175),Vector2(x-40,264),color.darkened(.5),1)
		draw_line(Vector2(x+40,175),Vector2(x+40,264),color.darkened(.5),1)
		if not locked:
			slab(Rect2(x-5,117,12,43),Color("849ca4"),3)
			slab(Rect2(x-5,151,31,12),Color("9bb0b7"),3)
			for n in range(4): draw_line(Vector2(x-3,122+n*8),Vector2(x+5,122+n*8),Color("bfd0ce"),1)
		text_at(Vector2(x-18,293),"A" + str(i+1) if not locked else "LOCKED",19 if not locked else 12,color)
		if locked:
			draw_circle(Vector2(x,219),15,Color("304752"))
			text_at(Vector2(x-5,224),"+",20,Color("7e97a4"))
	# Runway: bright markings, threshold bars, distance signs, edge lighting.
	draw_rect(Rect2(73,397,879,100),Color("59716e"))
	draw_rect(Rect2(78,403,869,88),Color("142630"))
	draw_rect(Rect2(81,407,863,80),Color("20313a"))
	draw_line(Vector2(91,412),Vector2(936,412),Color("899f9e"),2)
	draw_line(Vector2(91,482),Vector2(936,482),Color("899f9e"),2)
	for x in range(210,855,56): draw_rect(Rect2(x,445,28,4),Color("c7d5d1"))
	for x in [110,127,144,875,892,909]:
		draw_rect(Rect2(x,420,8,15),Color("ccd8d4"))
		draw_rect(Rect2(x,459,8,15),Color("ccd8d4"))
	text_at(Vector2(167,456),"09",27,Color("dae4df"))
	text_at(Vector2(825,456),"27",27,Color("dae4df"))
	for x in range(92,944,30):
		for y in [404,490]:
			if night: draw_circle(Vector2(x,y),5,Color(0.5,0.8,0.9,.07))
			draw_circle(Vector2(x,y),1.7,Color("d6eee2"))
	for y in [420,433,447,461,474]:
		draw_circle(Vector2(87,y),2,TEAL)
		draw_circle(Vector2(939,y),2,Color("ff7f73"))
	# Windsock and weather display.
	draw_line(Vector2(942,558),Vector2(942,519),Color("adc6c7"),2)
	var flutter = 0.0 if reduced_motion else sin(clock*3)*3
	draw_colored_polygon(PackedVector2Array([Vector2(942,519),Vector2(972,521+flutter),Vector2(972,528+flutter),Vector2(942,530)]),AMBER)
	draw_line(Vector2(952,520),Vector2(952,529),Color("f5e9ca"),5)
	text_at(Vector2(36,551),"09 / 27",25,Color("b8d2ce"))
	text_at(Vector2(36,574),"WIND  240° / 08 KT     •     VISIBILITY  10 KM",13)
	text_at(Vector2(36,605),"COASTAL INTERNATIONAL   /   GROUND CONTROL",12,Color("6d939b"))
	# Aircraft and live ground-service vehicles.
	for f in sim.flights:
		if f.state in ["departed", "diverted"]: continue
		var pos = plane_position(f)
		var angle = plane_angle(f)
		var selected = int(f.id) == sim.selected_id
		var plane_scale = 1.13 if f.wide else 0.94
		if f.state == "holding": plane_scale *= 0.65
		if f.state in ["landing","takeoff"]:
			draw_line(pos+Vector2(-40,5),pos+Vector2(-90,5),Color(0.8,0.95,1,.12),3,true)
		draw_plane(pos,angle,Color(str(f.color)),plane_scale,selected)
		if f.state in ["gate", "ready"]:
			var progress = 0.0
			for service in AirportSimulation.SERVICE_NAMES:
				if float(f.services[service]) < 0: progress += 1.0/3
			draw_rect(Rect2(pos+Vector2(-28,47),Vector2(56,4)),Color("172b37"))
			draw_rect(Rect2(pos+Vector2(-28,47),Vector2(56*progress,4)),TEAL)
			var j = 0
			for service in AirportSimulation.SERVICE_NAMES:
				if float(f.services[service]) > 0:
					var offset_x = -39.0 + j*37
					var vehicle_pos = pos + Vector2(offset_x,13+sin(clock*2+j)*2)
					slab(Rect2(vehicle_pos,Vector2(14,9)),[AMBER,Color("89b7ff"),TEAL][j],2)
					draw_circle(vehicle_pos+Vector2(3,10),2,Color("12232e"))
					draw_circle(vehicle_pos+Vector2(11,10),2,Color("12232e"))
				j += 1
		if f.state != "holding":
			text_at(pos+Vector2(-24,-46),str(f.code),14,Color("dcece8"))
	# Safe protected runway overlay.
	if sim.runway_id != -1:
		draw_rect(Rect2(368,510,269,29),Color("1b303c"))
		draw_circle(Vector2(382,525),3,AMBER)
		text_at(Vector2(394,530),"RUNWAY RESERVED  /  " + sim.runway_name(),14,AMBER)
	draw_set_transform(Vector2.ZERO)

func plane_position(f: Dictionary) -> Vector2:
	var p = clampf(float(f.progress),0,1)
	var x = GATE_X[clampi(int(f.gate),0,5)]
	match str(f.state):
		"holding":
			var idx = int(f.id)%4
			var phase = float(idx)*1.6 + (0 if reduced_motion else clock*0.08)
			return Vector2(555+cos(phase)*225,568+sin(phase)*21)
		"landing": return Vector2(1030,447).lerp(Vector2(145,447),p)
		"taxi_in": return along([Vector2(145,447),Vector2(145,340),Vector2(x,340),Vector2(x,215)],p)
		"gate", "ready": return Vector2(x,215)
		"taxi_out": return along([Vector2(x,215),Vector2(x,340),Vector2(145,340),Vector2(145,447)],p)
		"takeoff": return Vector2(145,447).lerp(Vector2(1070,447),p*p)
	return Vector2(-100,-100)

func plane_angle(f: Dictionary) -> float:
	match str(f.state):
		"holding": return PI/2
		"landing": return -PI/2
		"takeoff": return PI/2
		"gate", "ready": return 0.0
		_:
			var before = f.duplicate()
			before.progress = maxf(0,float(f.progress)-.005)
			var direction = plane_position(f)-plane_position(before)
			return direction.angle()+PI/2 if direction.length()>0.01 else 0.0

func along(points: Array, t: float) -> Vector2:
	var length = 0.0
	for i in range(points.size()-1): length += points[i].distance_to(points[i+1])
	var remaining = t*length
	for i in range(points.size()-1):
		var segment = points[i].distance_to(points[i+1])
		if remaining <= segment: return points[i].lerp(points[i+1],remaining/segment) if segment>0 else points[i]
		remaining -= segment
	return points.back()

func transformed(points: Array, origin: Vector2, angle: float, scale_value: float) -> PackedVector2Array:
	var result = PackedVector2Array()
	for p in points: result.append(origin + (p as Vector2).rotated(angle)*scale_value)
	return result

func draw_plane(pos: Vector2, angle: float, accent: Color, scale_value: float, selected: bool) -> void:
	if selected:
		draw_arc(pos,39*scale_value,0,TAU,40,TEAL,1.5,true)
		for v in [Vector2(-46,0),Vector2(46,0),Vector2(0,-46),Vector2(0,46)]:
			draw_line(pos+v*scale_value,pos+v*0.87*scale_value,TEAL,2,true)
	var outline = [Vector2(0,-34),Vector2(5,-25),Vector2(6,-7),Vector2(35,11),Vector2(35,17),Vector2(6,8),Vector2(5,25),Vector2(15,33),Vector2(15,37),Vector2(0,32),Vector2(-15,37),Vector2(-15,33),Vector2(-5,25),Vector2(-6,8),Vector2(-35,17),Vector2(-35,11),Vector2(-6,-7),Vector2(-5,-25)]
	draw_colored_polygon(transformed(outline,pos+Vector2(5,7),angle,scale_value),Color(0,0,0,.25))
	draw_colored_polygon(transformed(outline,pos,angle,scale_value),Color("d6e4e3"))
	draw_colored_polygon(transformed([Vector2(0,-33),Vector2(4,-24),Vector2(4,25),Vector2(0,32),Vector2(-3,25),Vector2(-3,-24)],pos,angle,scale_value),Color("f2f7f2"))
	draw_colored_polygon(transformed([Vector2(0,15),Vector2(4,29),Vector2(0,35),Vector2(-4,29)],pos,angle,scale_value),accent)
	draw_colored_polygon(transformed([Vector2(-4,-23),Vector2(0,-26),Vector2(4,-23),Vector2(3,-20),Vector2(-3,-20)],pos,angle,scale_value),Color("24506b"))
	for v in [Vector2(-14,7),Vector2(14,7)]:
		draw_line(pos+(v+Vector2(0,-7)).rotated(angle)*scale_value,pos+(v+Vector2(0,4)).rotated(angle)*scale_value,Color("9bb1b5"),4*scale_value,true)
	if fmod(clock,1.3)<.65:
		draw_circle(pos+Vector2(-34,15).rotated(angle)*scale_value,1.5,Color("ff8078"))
		draw_circle(pos+Vector2(34,15).rotated(angle)*scale_value,1.5,TEAL)
