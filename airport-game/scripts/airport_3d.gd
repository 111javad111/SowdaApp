extends Control
## Real mesh-based 3D world. Geometry is original, generated locally; no flat-map illusion.
signal walk_changed(active: bool)
const Kit=preload("res://scripts/visual_kit.gd")
const WalkMath=preload("res://scripts/walk_math.gd")
const WalkHUD=preload("res://scripts/walk_hud.gd")
signal flight_tapped(id: int)
signal gate_tapped(index: int)
var sim: AirportSimulation
var night: bool = false
var reduced_motion: bool = false
var high_quality: bool = true
var viewport: SubViewport
var camera: Camera3D
var scene: Node3D
var sunlight: DirectionalLight3D
var environment: Environment
var planes: Dictionary = {}
var trucks: Dictionary = {}
var static_groups: Dictionary = {}
var materials: Dictionary = {}
var passenger_body: MultiMeshInstance3D
var passenger_head: MultiMeshInstance3D
var passenger_bags: MultiMeshInstance3D
var limbs: Array = []
var transit: Array = []
var boarding_taxi: Node3D
var boarding_bus: Node3D
var boarding_coach: Node3D
var queue_signs: Dictionary={}
var extra_people: Array=[]
const ROUTE_X={"taxi":-60.0,"minibus":-20.0,"bus":20.0,"metro":60.0}
var gate_markers: Array = []
var world_signs: Array = []
var second_strip: Node3D
var metro_station: Node3D
var terminal_tower: Node3D
var metro_train: Node3D
var conveyor_bags: MultiMeshInstance3D
var clock: float = 0.0
var yaw: float = -.48
var zoom: float = 125.0
var focus: Vector3 = Vector3(0,0,-7)
var camera_mode: int = 0
var first_person: bool = false
var walk_paused: bool = false
var walker=WalkMath.new()
var walk_position=Vector2(0,-42)
var look_yaw: float = 0.0
var look_pitch: float = -.08
var move_stick=Vector2.ZERO
var move_touch: int = -1
var look_touch: int = -1
var mouse_look: bool = false
var mouse_move: bool = false
var walk_hud: Control
var walk_zone: int = 0
var walk_distance: float = 0
var _walk_log_distance: float = 0
var _people_clock: float = 1
var _ground_clock: float = 1
var _last_night: int = -1
var people_drawn: int = 0
var people_full_detail: int = 0
var instance_writes: int = 0
var pedestrian_updates: int = 0
var top_static: Array = []
var walk_static: Array = []
var detail_nodes: Array = []
const WALK_ZONES=[Vector2(-5,-42),Vector2(0,-23),Vector2(0,-53),Vector2(0,8),Vector2(0,-70),Vector2(57,-94)]
const WALK_NAMES=["سالن ورود","گذرنامه","تحویل چمدان","محوطهٔ جایگاه‌ها","ایستگاه شهر","سکوی مترو"]
const BODY_COLORS=[Color("e9b364"),Color("64b9bb"),Color("b087ae"),Color("e0d9c4")]
var drag_start: Vector2
var dragged: bool = false
var label_font = preload("res://assets/Vazirmatn-Bold.ttf")
const GATES = [-72.0, -43.0, -14.0, 15.0, 44.0, 73.0]
const MAX_PEOPLE = 192

func material(color: Color) -> StandardMaterial3D:
	var key = color.to_html()
	if not materials.has(key):
		var m = StandardMaterial3D.new()
		m.albedo_color = color; m.roughness = .55
		m.texture_filter=BaseMaterial3D.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS_ANISOTROPIC
		materials[key] = m
	return materials[key]

func box(parent: Node3D, at: Vector3, extent: Vector3, color: Color, batch: bool = false, solid: bool = true) -> MeshInstance3D:
	if solid and extent.y>=.7 and at.y-extent.y*.5<=2.4 and at.y+extent.y*.5>=1.0 and parent==scene:
		walker.add_obstacle(Rect2(Vector2(at.x-extent.x*.5,at.z-extent.z*.5),Vector2(extent.x,extent.z)))
	if batch:
		var key = color.to_html()
		if not static_groups.has(key): static_groups[key] = []
		static_groups[key].append(Transform3D(Basis.from_scale(extent),at))
		return null
	var mesh = Kit.rounded_box()
	var node = MeshInstance3D.new(); node.mesh = mesh; node.material_override = material(color)
	parent.add_child(node); node.position = at; node.scale=extent
	return node

func sphere(parent: Node3D, at: Vector3, extent: Vector3, color: Color) -> MeshInstance3D:
	var mesh = Kit.sphere_mesh()
	var node = MeshInstance3D.new(); node.mesh = mesh; node.material_override = material(color)
	parent.add_child(node); node.position = at; node.scale = extent*Vector3(1,2,1)
	if parent==scene: node.set_meta("kit_static",true)
	return node

func sign3d(parent: Node3D, at: Vector3, text: String, pixels: int = 44) -> Label3D:
	var l = Label3D.new(); l.text = text; l.font = label_font; l.font_size = pixels
	l.pixel_size = .009 if first_person else .055; l.outline_size = 8; l.modulate = Color("e1f5f0")
	l.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	l.visibility_range_end=95
	l.no_depth_test = false; parent.add_child(l); l.position = at
	world_signs.append(l)
	return l

func make_static_batch(transforms: Array, color: Color) -> MultiMeshInstance3D:
	var multi=MultiMesh.new(); multi.transform_format=MultiMesh.TRANSFORM_3D
	multi.mesh=BoxMesh.new(); multi.instance_count=transforms.size()
	for i in range(multi.instance_count): multi.set_instance_transform(i,transforms[i])
	var node=MultiMeshInstance3D.new(); node.multimesh=multi; node.material_override=material(color)
	var ground_only=true
	for transform in transforms:
		if transform.origin.y>=.9 or maxf(transform.basis.get_scale().x,transform.basis.get_scale().z)<=30: ground_only=false; break
	# Ground still receives building/people shadows, but never self-shadows.
	if ground_only: node.cast_shadow=GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	scene.add_child(node); return node

func flush_static() -> void:
	# Overview uses global material batches. Perspective uses 40 m spatial batches,
	# so Godot's frustum culler can reject a district rather than one giant AABB.
	for key in static_groups:
		top_static.append(make_static_batch(static_groups[key],Color(key)))
		var tiles={}
		for transform in static_groups[key]:
			var extent=transform.basis.get_scale()
			var tile=Vector2i(floori(transform.origin.x/40),floori(transform.origin.z/40)) if maxf(extent.x,extent.z)<40 else Vector2i(999,999)
			if not tiles.has(tile): tiles[tile]=[]
			tiles[tile].append(transform)
		for tile in tiles:
			var node=make_static_batch(tiles[tile],Color(key)); node.visible=false
			# Base shells and detail batches share camera-frustum culling, not mismatched distance cutoffs.
			walk_static.append(node)
	static_groups.clear()

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_STOP
	clip_contents = true
	var container = SubViewportContainer.new(); container.stretch = true
	container.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	container.mouse_filter = Control.MOUSE_FILTER_IGNORE; add_child(container)
	viewport = SubViewport.new(); viewport.size = Vector2i(1000,600)
	viewport.own_world_3d = true; viewport.handle_input_locally = false
	viewport.msaa_3d = Viewport.MSAA_4X
	viewport.positional_shadow_atlas_size=1024
	container.add_child(viewport)
	scene = Node3D.new(); viewport.add_child(scene)
	var world_env = WorldEnvironment.new(); environment = Environment.new()
	environment.background_mode = Environment.BG_SKY
	var sky=Sky.new(); var sky_mat=ProceduralSkyMaterial.new()
	sky_mat.sky_top_color=Color("4a789e"); sky_mat.sky_horizon_color=Color("cedde0")
	sky_mat.ground_bottom_color=Color("6d7f77"); sky_mat.ground_horizon_color=Color("cedde0")
	sky.sky_material=sky_mat; environment.sky=sky
	environment.reflected_light_source=Environment.REFLECTION_SOURCE_SKY
	environment.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	environment.ambient_light_color = Color("c6e1ea"); environment.ambient_light_energy = .25
	environment.tonemap_mode = Environment.TONE_MAPPER_LINEAR
	world_env.environment = environment; scene.add_child(world_env)
	sunlight = DirectionalLight3D.new(); sunlight.rotation_degrees = Vector3(-48,-32,0)
	sunlight.light_color = Color("fff1d1"); sunlight.light_energy = .8
	# One bounded directional shadow map, shared meshes and instancing keep cost controlled.
	sunlight.shadow_enabled = true; sunlight.directional_shadow_max_distance=90
	sunlight.shadow_bias=.12; sunlight.shadow_normal_bias=2.0; sunlight.directional_shadow_mode=DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS; scene.add_child(sunlight)
	camera = Camera3D.new(); camera.projection = Camera3D.PROJECTION_ORTHOGONAL
	camera.far = 800; scene.add_child(camera); camera.current = true
	_build_world(); _architectural_detail(); print("SKYPORT_DETAIL_BATCHES ",Kit.batch_static(scene)); flush_static(); _make_people(); set_quality(high_quality); _update_camera()
	print("SKYPORT_3D_READY")

func _build_world() -> void:
	# Coastal terrain, retaining walls, shoreline and a pair of independent runways.
	box(scene,Vector3(0,-2,0),Vector3(430,2,330),Color("398da8"),true)
	box(scene,Vector3(0,-.8,-5),Vector3(246,2,196),Color("709d88"),true)
	box(scene,Vector3(0,-.5,92),Vector3(250,2,3),Color("d8cfad"),true)
	box(scene,Vector3(0,.2,2),Vector3(205,.4,52),Color("82989d"),true)
	_runway(scene,43,0)
	second_strip = Node3D.new(); scene.add_child(second_strip); _runway(second_strip,76,1)
	# Open-roof arrivals hall: every passenger processing zone remains visible.
	box(scene,Vector3(0,.2,-45),Vector3(193,.6,57),Color("e0d9c8"),true)
	for x in [-98.0,98.0]: box(scene,Vector3(x,3.5,-44),Vector3(1.2,7,58),Color("e7e8d9"),true)
	# Two genuine door openings in both rendered geometry and analytic collision.
	for section in [[-62,70],[0,38],[62,70]]:
		box(scene,Vector3(section[0],2.2,-17),Vector3(section[1],4.4,1.1),Color("467c8b"),true)
	for x in [-23,23]:
		box(scene,Vector3(x,5,-17),Vector3(8,1,1.1),Color("88bbae"),true)
		sign3d(scene,Vector3(x,5.8,-17),"ورود / خروج",24)
	for x in range(-92,98,8):
		box(scene,Vector3(x,3,-17),Vector3(.6,7,1.5),Color("e0e8de"),true)
	# Architectural canopy on the west wing, roofless central hall is deliberate cutaway.
	box(scene,Vector3(-82,8,-44),Vector3(27,1,57),Color("f4eee0"),true)
	# Passport kiosks and queue islands.
	for i in range(8):
		var x = -68 + i*18
		box(scene,Vector3(x,1.05,-32),Vector3(5,1.1,2),Color("1c6a78"),true)
		box(scene,Vector3(x,2.0,-32),Vector3(1.3,.65,.15),Color("71d7c8"),true)
		for j in range(3): box(scene,Vector3(x-3,.7,-24-j*2),Vector3(.2,1.4,.2),Color("bcac7c"),true)
	# Seating, shops, floor wayfinding and planters make the cutaway hall readable.
	for x in range(-72,80,12):
		for row in range(2):
			box(scene,Vector3(x,1.2,-60-row*3),Vector3(7,.6,1.5),Color("487b87"),true)
			box(scene,Vector3(x,1.9,-60.6-row*3),Vector3(7,1.4,.4),Color("659c9d"),true)
			for side in [-2.5,2.5]: box(scene,Vector3(x+side,.5,-60-row*3),Vector3(.3,1,.8),Color("70898a"),true)
	for x in [-86,86]:
		box(scene,Vector3(x,2,-54),Vector3(9,4,10),Color("c19d72"),true)
		box(scene,Vector3(x,4.2,-54),Vector3(10,.6,11),Color("457d83"),true)
		box(scene,Vector3(x,2,-48.8),Vector3(8,1.8,.3),Color("3b6571"),true)
		sign3d(scene,Vector3(x,7,-54),"کافه" if x<0 else "فروشگاه",28)
	for x in range(-72,80,24):
		box(scene,Vector3(x,.55,-38),Vector3(3,1.1,3),Color("b6b79f"),true)
		sphere(scene,Vector3(x,2,-38),Vector3(1.9,1.5,1.9),Color("4d7955"))
	for x in range(-86,88,9): box(scene,Vector3(x,.57,-56),Vector3(3,.05,.25),Color("b09c6e"),true)
	# Passport officers, desk documents and screens are visible in close inspection.
	for i in range(8):
		var x=-68+i*18
		Kit.instance(scene,Kit.capsule_mesh(),Vector3(x,1.62,-34),Vector3(.48,.38,.30),Kit.pbr(Color("294861")))
		Kit.instance(scene,Kit.sphere_mesh(),Vector3(x,2.18,-34),Vector3(.30,.35,.30),Kit.pbr(Color("d7b594")))
		Kit.instance(scene,Kit.sphere_mesh(),Vector3(x,2.30,-34),Vector3(.32,.20,.32),Kit.pbr(Color("263e55")))
		for side in [-1,1]: Kit.instance(scene,Kit.capsule_mesh(),Vector3(x+side*.14,.98,-34),Vector3(.16,.34,.18),Kit.pbr(Color("294861")))
		box(scene,Vector3(x+1.6,1.7,-31.7),Vector3(.7,.1,.8),Color("f5eee1"),true)
	# Four baggage carousels: dark belt, bright center and moving luggage.
	for x in [-63,-21,21,63]:
		box(scene,Vector3(x,.8,-48),Vector3(24,1.6,7),Color("334d5a"),true)
		box(scene,Vector3(x,1.1,-48),Vector3(18,1.4,3),Color("acb8b1"),true)
		for j in range(6): box(scene,Vector3(x-10+j*4,1.7,-45.5),Vector3(.7,.8,1),Color("cfaf79"),true)
	sign3d(scene,Vector3(0,9,-19),"ترمینال ورودی | گذرنامه",48)
	sign3d(scene,Vector3(0,8,-51),"تحویل چمدان",42)
	# Conveyor luggage is animated with one instanced draw call.
	conveyor_bags = MultiMeshInstance3D.new()
	var luggage = MultiMesh.new(); luggage.transform_format = MultiMesh.TRANSFORM_3D
	luggage.mesh = BoxMesh.new(); luggage.instance_count = 32
	conveyor_bags.multimesh = luggage; conveyor_bags.material_override = material(Color("b68059")); scene.add_child(conveyor_bags)
	for i in range(6):
		var x = GATES[i]
		# Guide lines, jet bridge, and a clearly numbered stand.
		box(scene,Vector3(x,.5,1),Vector3(.35,.1,26),Color("f5d37b"),true)
		box(scene,Vector3(x-6,2.7,-10),Vector3(3,3,14),Color("c9d7ce"),true)
		box(scene,Vector3(x-3,2.7,-4),Vector3(7,3,3),Color("478c98"),true)
		var marker = sign3d(scene,Vector3(x,1,15),"جایگاه "+"۱۲۳۴۵۶"[i],28); gate_markers.append(marker)
	# Hangar and service depot; facade reflects the engine/cabin upgrade levels.
	box(scene,Vector3(-105,5,6),Vector3(16,10,33),Color("adc4bc"),true)
	box(scene,Vector3(-96,3,8),Vector3(.4,6,18),Color("365c70"),true)
	sign3d(scene,Vector3(-106,14,7),"آشیانه",32)
	# Control tower.
	box(scene,Vector3(106,10,-25),Vector3(5,20,5),Color("e8dbbb"),true)
	box(scene,Vector3(106,21,-25),Vector3(12,4,12),Color("275b6b"),true)
	box(scene,Vector3(106,24,-25),Vector3(13,1,13),Color("e5dfc9"),true)
	terminal_tower = Node3D.new(); scene.add_child(terminal_tower)
	box(terminal_tower,Vector3(85,7,-59),Vector3(16,14,16),Color("afcac5"))
	walker.add_obstacle(Rect2(77,-67,16,16))
	# Road, bus bays, elevated metro and city skyline.
	box(scene,Vector3(0,.4,-81),Vector3(242,.6,16),Color("314f60"),true)
	for x in range(-115,115,8): box(scene,Vector3(x,.78,-81),Vector3(4,.05,.25),Color("f6eac7"),true)
	for i in range(12): box(scene,Vector3(-7+i*1.2,.8,-76),Vector3(.65,.06,5),Color("e5e8d5"),true)
	for i in range(4):
		var x = -60+i*40
		box(scene,Vector3(x,3,-73),Vector3(17,.7,5),Color("619c9c"),true)
		sign3d(scene,Vector3(x,8,-73),["تاکسی","مینی‌بوس","اتوبوس","مترو"][i],32)
	metro_station = Node3D.new(); scene.add_child(metro_station)
	for x in range(-115,116,20): box(metro_station,Vector3(x,3,-95),Vector3(1,6,2),Color("aebeb8"))
	box(metro_station,Vector3(0,6,-95),Vector3(250,1,5),Color("a4baba"))
	for z in [-96.5,-93.5]: box(metro_station,Vector3(0,6.7,z),Vector3(249,.2,.2),Color("314b61"))
	metro_train = Node3D.new(); metro_station.add_child(metro_train)
	for i in range(3):
		box(metro_train,Vector3(i*12,8,-95),Vector3(11,3,3.7),Color("5cc1ba"))
		box(metro_train,Vector3(i*12,8.6,-92.95),Vector3(9,1.2,.2),Color("204f68"))
	for i in range(12): box(metro_station,Vector3(57,0.3+i*.5,-73-i*1.6),Vector3(4,.6+i,1.5),Color("b4c8be"),false,false)
	boarding_taxi=_vehicle(Color("f3bc4d")); scene.add_child(boarding_taxi)
	box(boarding_taxi,Vector3(0,2.6,0),Vector3(.9,.4,.6),Color("fff3d1"))
	boarding_coach=_vehicle(Color("dd8265"),true); scene.add_child(boarding_coach)
	boarding_bus=_vehicle(Color("9dd5c9"),true); scene.add_child(boarding_bus)
	for i in range(20):
		var x = -130+i*14; var height = 7+(i*13)%20
		box(scene,Vector3(x,height*.5,-122-(i%3)*7),Vector3(9,height,9),Color("64979f"),true)
	# Planted promenades, edge lights, fenced perimeter, airport access.
	for i in range(36):
		var x = -115+(i%18)*13; var z = -102 if i<18 else 91
		box(scene,Vector3(x,1.5,z),Vector3(.6,3,.6),Color("796a52"),true)
		sphere(scene,Vector3(x,4,z),Vector3(3.6,3.2,3.6),Color("3c7256"))
		sphere(scene,Vector3(x+1.1,5.5,z),Vector3(2.7,2.1,2.7),Color("5b8860"))
	for i in range(8):
		var car = _vehicle(Color("efc36e") if i%2==0 else Color("dae7d4"),i%2!=0)
		scene.add_child(car); transit.append(car)

func _runway(parent: Node3D, z: float, index: int) -> void:
	var batching = parent == scene
	box(parent,Vector3(0,.25,z),Vector3(220,.4,15),Color("263f50"),batching)
	for x in range(-102,104,12): box(parent,Vector3(x,.5,z),Vector3(5,.05,.4),Color("f4efdf"),batching)
	for x in [-104,104]:
		for j in range(5): box(parent,Vector3(x,.5,z-5+j*2.5),Vector3(5,.05,1),Color("e0e8d7"),batching)
	for x in range(-106,110,10):
		for edge in [-7,7]: box(parent,Vector3(x,.7,z+edge),Vector3(.5,.3,.5),Color("95ebd2"),batching)
	sign3d(parent,Vector3(0,2,z+10),"باند "+"۱۲"[index]+"  |  ۰۹ / ۲۷",30)
	# Independent feeder taxi lane from each runway to apron.
	box(parent,Vector3(-87,.2,(z+22)*.5),Vector3(9,.3,z-22),Color("71898c"),batching)

func _vehicle(color: Color, large: bool = false) -> Node3D:
	return Kit.vehicle(color,large)

func _airplane(f: Dictionary) -> Node3D:
	var n = Node3D.new()
	var white = Color("edf0dd"); var accent = Color(str(f.color))
	# Longitudinal axis is X; ellipsoid fuselage, swept wing meshes, tail and engines.
	sphere(n,Vector3(0,2.2,0),Vector3(9,1.4,1.4),white)
	sphere(n,Vector3(3.5,2.5,0),Vector3(2.3,.6,1.25),Color("3a6f84"))
	_wings(n,accent)
	box(n,Vector3(-.7,2.1,1.3),Vector3(10,.3,.15),accent)
	for side in [-1,1]:
		box(n,Vector3(-2,2.4,side*8.7),Vector3(1.4,.8,.3),accent)
	box(n,Vector3(-6.2,4,0),Vector3(2.3,4,.55),accent)
	box(n,Vector3(-5.9,2.5,0),Vector3(2.8,.25,7),white)
	for z in [-3.5,3.5]:
		sphere(n,Vector3(.2,1.6,z),Vector3(1.8,.85,.85),Color("bfd0cf"))
		box(n,Vector3(-2.6,.5,z*.35),Vector3(1.2,.8,.6),Color("344853"))
	for i in range(9): box(n,Vector3(-4.5+i,2.65,1.2),Vector3(.3,.45,.1),Color("356776"))
	box(n,Vector3(4.7,.5,0),Vector3(.6,1,.6),Color("344853"))
	if f.wide: n.scale = Vector3.ONE*1.22
	sign3d(n,Vector3(0,7,0),str(f.code),24)
	return n

func _wings(n: Node3D, color: Color) -> void:
	for side in [-1.0,1.0]:
		var wing=Kit.extruded_polygon(n,PackedVector2Array([Vector2(2.8,side*.6),Vector2(-2.8,side*9.5),Vector2(-4,side*9.5),Vector2(-3.7,side*.6)]),.2,Kit.pbr(Color("e4e8e4"),.35,.3))
		wing.position.y=2.1
		var tip=box(n,Vector3(-3.4,2.65,side*9.3),Vector3(1.1,1.2,.15),color); tip.rotation.x=side*.2

func _make_people() -> void:
	for kind in range(15):
		var mm = MultiMesh.new(); mm.transform_format = MultiMesh.TRANSFORM_3D; mm.use_colors = true
		if kind in [1,7,11,12,13]: mm.mesh=Kit.sphere_mesh()
		elif kind==2 or kind in [8,9]: mm.mesh=Kit.rounded_box(4)
		else: mm.mesh=Kit.capsule_mesh()
		mm.instance_count = MAX_PEOPLE; mm.visible_instance_count = 0
		var node = MultiMeshInstance3D.new(); node.multimesh = mm
		var m = StandardMaterial3D.new(); m.vertex_color_use_as_albedo = true; m.roughness = .9
		node.material_override = m; scene.add_child(node)
		if kind==0: passenger_body=node
		elif kind==1: passenger_head=node
		elif kind==2: passenger_bags=node
		elif kind<7: limbs.append(node)
		else: extra_people.append(node)

func passenger_position(batch: Dictionary) -> Vector3:
	var x = GATES[clampi(int(batch.gate),0,5)] + (int(batch.index)%3-1)*1.4
	var t = clampf(float(batch.time)/float(batch.duration),0,1)
	var desk = -68.0+(int(batch.index)%8)*18
	match str(batch.stage):
		"deplane": return Vector3(x,0,-3).lerp(Vector3(desk,0,-24),t)
		"passport_queue": return Vector3(desk,0,-25+(int(batch.index)/8)*2)
		"passport": return Vector3(desk,0,-28).lerp(Vector3(desk,0,-35),t)
		"baggage_wait": return Vector3(-63+(int(batch.index)%4)*42,0,-40)
		"baggage":
			return Vector3(-63+(int(batch.index)%4)*42,0,-40).lerp(Vector3(-63+(int(batch.index)%4)*42,0,-53),t)
		"curb": return Vector3(x,0,-55).lerp(Vector3(ROUTE_X.get(batch.route,0),0,-70),t)
		"transport_queue": return Vector3(ROUTE_X.get(batch.route,0),0,-70)
		"boarding_visual": return Vector3(ROUTE_X.get(batch.route,0),0,-70).lerp(Vector3(ROUTE_X.get(batch.route,0),0,-77),t)
	return Vector3(0,-100,0)

func _draw_people() -> void:
	var count=0; var detailed=0; instance_writes=0; pedestrian_updates+=1
	# Expand batches only into a bounded visual pool. Queue order and counts come from FIFO tickets.
	var order=sim.passenger_batches.duplicate()
	for route in ROUTE_X:
		var v=sim.transit.vehicles[route]
		if v.phase!="boarding": continue
		var boarding_offset=0
		for entry in v.manifest:
			order.append({"boarding_offset":boarding_offset,"stage":"boarding_visual","route":route,"count":entry.amount,"flight":entry.flight,"index":entry.index,"gate":0,"time":v.time,"duration":sim.transit.duration(route),"ticket":-1})
			boarding_offset+=mini(8,int(entry.amount))
	order.sort_custom(func(a,b): return int(a.get("ticket",0))<int(b.get("ticket",0)))
	var ranks={"taxi":0,"minibus":0,"bus":0,"metro":0}
	for batch in order:
		if batch.stage in ["exited","transport"] or float(batch.time)<0: continue
		var queued=batch.stage=="transport_queue"
		var logical=int(batch.get("remaining",batch.count)) if queued else int(batch.count)
		var shown=mini(logical,32 if queued else (8 if batch.stage=="boarding_visual" else 3))
		for person in range(shown):
			if count>=MAX_PEOPLE: break
			var pos=passenger_position(batch)
			if queued:
				var rank=int(ranks.get(batch.route,0)); ranks[batch.route]=rank+1
				if rank>=32: continue
				pos=queue_position(batch.route,rank)
			elif batch.stage=="boarding_visual":
				var rank=int(batch.boarding_offset)+person
				var progress=clampf(float(batch.time)/float(batch.duration)*1.5-rank*.045,0,1)
				if progress>=1: continue
				var x=float(ROUTE_X.get(batch.route,0))
				pos=Vector3(x+(rank/8)*1.05,0,-70+(rank%8)*.70).lerp(Vector3(x,0,-76),progress)
				if batch.route=="metro": pos+=Vector3(0,6,-22)
			else: pos+=Vector3((person%2)*.8,0,(person/2)*.8)
			if pos.y<1: pos.y=.56 if pos.z< -17 and pos.z> -74 else .74
			else: pos.y=6.65
			var tier=WalkMath.detail_tier(pos,camera.position,first_person)
			if tier==0: continue
			var walking=not queued and batch.stage in ["deplane","passport","baggage","curb","boarding_visual"] and not reduced_motion
			var bob=sin(clock*8+count)*.025 if walking else 0.0
			var person_scale=.93+float((int(batch.flight)+person)%5)*.035
			var base=pos+Vector3(0,bob,0)
			_put_person(passenger_body,count,base+Vector3(0,1.16,0),Vector3(.48,.35,.29)*person_scale,BODY_COLORS[(int(batch.index)+person)%4])
			_put_person(passenger_head,count,base+Vector3(0,1.69,-.025),Vector3(.28,.34,.29)*person_scale,Color("d2a27f"))
			var carrying=queued or batch.stage=="curb"
			_put_person(passenger_bags,count,base+Vector3(.5,.3,.14),Vector3(.30,.49,.23) if carrying else Vector3.ZERO,Color("354f68"))
			if tier==2:
				var stride=cos(clock*8+count)*.32 if walking else 0.0
				for j in range(4):
					var side=-1.0 if j%2==0 else 1.0
					var scale_limb=Vector3(.145,.39,.16) if j<2 else Vector3(.13,.30,.14)
					var limb_pos=Vector3(side*.13,.47,0) if j<2 else Vector3(side*.30,1.12,0)
					var basis=Basis(Vector3.RIGHT,stride*side*(1 if j<2 else -1)).scaled(scale_limb)
					limbs[j].multimesh.set_instance_transform(detailed,Transform3D(basis,base+limb_pos))
					limbs[j].multimesh.set_instance_color(detailed,Color("344454") if j<2 else BODY_COLORS[(int(batch.index)+person)%4]); instance_writes+=2
				_put_person(extra_people[0],detailed,base+Vector3(0,1.79,.015),Vector3(.30,.22,.30),Color("40352e"))
				for j in range(2): _put_person(extra_people[j+1],detailed,base+Vector3(-.13+j*.26,.10,-.075),Vector3(.17,.16,.32),Color("252b33"))
				_put_person(extra_people[3],detailed,base+Vector3(.5,.69,.14),Vector3(.035,.13,.035) if carrying else Vector3.ZERO,Color("a9b7ba"))
				_put_person(extra_people[4],detailed,base+Vector3(0,1.68,-.17),Vector3(.065,.09,.08),Color("ce9c79"))
				for eye in range(2): _put_person(extra_people[5+eye],detailed,base+Vector3(-.062+eye*.124,1.735,-.155),Vector3(.032,.029,.025),Color("30363a"))
				_put_person(extra_people[7],detailed,base+Vector3(0,1.48,-.06),Vector3(.14,.08,.19),Color("f0e6d7"))
				detailed+=1
			count+=1
	for node in [passenger_body,passenger_head,passenger_bags]: node.multimesh.visible_instance_count=count
	for node in limbs+extra_people: node.multimesh.visible_instance_count=detailed
	people_drawn=count; people_full_detail=detailed

func _put_person(node: MultiMeshInstance3D, index: int, at: Vector3, extent: Vector3, color: Color) -> void:
	node.multimesh.set_instance_transform(index,Transform3D(Basis.from_scale(extent),at))
	node.multimesh.set_instance_color(index,color); instance_writes+=2

func plane_position(f: Dictionary) -> Vector3:
	var t = float(f.progress); var gx = GATES[clampi(int(f.gate),0,5)]
	var rz = 43.0 + 33.0*int(f.get("runway",0))
	match str(f.state):
		"holding": return Vector3(-112+sin(clock*.18+int(f.id))*20,24,-5+cos(clock*.18+int(f.id))*15)
		"landing": return Vector3(-140,22,rz).lerp(Vector3(75,0,rz),t)
		"taxi_in":
			if t<.35: return Vector3(75,0,rz).lerp(Vector3(-87,0,rz),t/.35)
			if t<.65: return Vector3(-87,0,rz).lerp(Vector3(gx,0,21),(t-.35)/.3)
			return Vector3(gx,0,21).lerp(Vector3(gx,0,0),(t-.65)/.35)
		"gate", "ready": return Vector3(gx,0,0)
		"taxi_out":
			if t<.4: return Vector3(gx,0,0).lerp(Vector3(gx,0,22),t/.4)
			return Vector3(gx,0,22).lerp(Vector3(-100,0,rz),(t-.4)/.6)
		"takeoff": return Vector3(-100,0,rz).lerp(Vector3(150,28,rz),t)
	return Vector3(0,-100,0)

func _process(delta: float) -> void:
	if sim==null or not is_instance_valid(camera): return
	clock += minf(delta,.1)
	if first_person: _step_walk(delta)
	_update_camera()
	_people_clock+=delta; _ground_clock+=delta
	if _last_night!=int(night):
		_last_night=int(night)
		environment.background_mode = Environment.BG_COLOR if night else Environment.BG_SKY
		environment.background_color = Color("112e49") if night else Color("8ac9d6")
		environment.ambient_light_energy = .18 if night else .25
		sunlight.light_energy = .22 if night else .8
	second_strip.visible = sim.runways==2
	metro_station.visible = sim.transport_level>=2
	terminal_tower.scale.y = 1.0+(sim.terminal-1)*.3
	for i in range(gate_markers.size()):
		gate_markers[i].modulate = Color("88f1d2") if i<sim.gates else Color("60777b")
	for f in sim.flights:
		var id = int(f.id)
		if f.state in ["departed","diverted"]:
			if planes.has(id): planes[id].queue_free(); planes.erase(id)
			if trucks.has(id): trucks[id].queue_free(); trucks.erase(id)
			continue
		if not planes.has(id):
			var n = _airplane(f); scene.add_child(n); planes[id]=n
		var plane = planes[id]
		var pos = plane_position(f); var direction = pos-plane.position
		if direction.length()>.02: plane.rotation.y = -atan2(direction.z,direction.x)
		if f.state in ["gate","ready"]: plane.rotation.y = PI*.5
		plane.position = pos
		# A baggage tractor actually travels to the aircraft while unloading;
		# luggage train returns to the arrivals carousel when the job completes.
		if f.state in ["gate","ready"]:
			if not trucks.has(id):
				var truck = _vehicle(Color("eab467")); scene.add_child(truck); trucks[id]=truck
				var cargo=Node3D.new(); cargo.name="Luggage"; truck.add_child(cargo)
				for j in range(2):
					box(truck,Vector3(-4-j*2.5,.8,0),Vector3(2,1,1.7),Color("bd9c6b"))
					for k in range(3): box(cargo,Vector3(-4.5-j*2.5+k*.5,1.65,0),Vector3(.4,.7,1),Color("567c8c"))
			var remaining = float(f.services.bags)
			var progress = 0.0 if remaining==0 else (clampf(1-remaining/16,0,1) if remaining>0 else 1.0)
			var start = Vector3(-103,0,13); var end = Vector3(GATES[int(f.gate)]+7,0,1)
			trucks[id].position = start.lerp(end,progress*2 if progress<.5 else 2-progress*2)
			trucks[id].visible = remaining>=0
			trucks[id].get_node("Luggage").visible = progress>=.5
	if _people_clock>=(.05 if first_person else .083333):
		_people_clock=0; _draw_people()
	if _ground_clock>=.1:
		_ground_clock=0; _animate_ground()

func _animate_ground() -> void:
	for i in range(transit.size()):
		var car = transit[i]
		car.position = Vector3(fposmod(clock*(3.0+i*.3)+i*31,255)-128,.74,-78 if i%2==0 else -84)
		car.rotation.y = 0 if i%2==0 else PI
	for route in ROUTE_X:
		var vehicle=boarding_taxi if route=="taxi" else (boarding_bus if route=="minibus" else (boarding_coach if route=="bus" else metro_train))
		var state=sim.transit.vehicles[route]
		var progress=clampf(float(state.time)/sim.transit.duration(route),0,1)
		var x=float(ROUTE_X[route])
		if state.phase=="approach": x-= (1-progress)*45
		elif state.phase=="travel": x+=progress*100
		vehicle.position=Vector3(x,0 if route=="metro" else .74,0 if route=="metro" else -77)
		if queue_signs.has(route):
			var waiting=sim.transit.waiting(route,sim.passenger_batches)
			queue_signs[route].text=_fa_digits(str(waiting)+" نفر | ظرفیت "+str(sim.Transit.SEATS[route]))
	for i in range(32):
		var center = -63.0+(i/8)*42
		var phase = fposmod(clock*1.8+(i%8)*6.5,52)
		var at: Vector3
		if phase<20: at=Vector3(center-10+phase,1.9,-45)
		elif phase<26: at=Vector3(center+10,1.9,-45-(phase-20))
		elif phase<46: at=Vector3(center+10-(phase-26),1.9,-51)
		else: at=Vector3(center-10,1.9,-51+(phase-46))
		conveyor_bags.multimesh.set_instance_transform(i,Transform3D(Basis.from_scale(Vector3(1,.8,.7)),at))
	_update_camera()

func _update_camera() -> void:
	if first_person:
		camera.projection=Camera3D.PROJECTION_PERSPECTIVE; camera.fov=75; camera.near=.08; camera.far=155
		camera.position=Vector3(walk_position.x,WalkMath.floor_height(walk_position,sim.transport_level>=2)+1.75,walk_position.y)
		camera.rotation=Vector3(look_pitch,look_yaw,0); return
	camera.projection=Camera3D.PROJECTION_ORTHOGONAL; camera.far=800; camera.near=.1
	var direction = Vector3(sin(yaw)*.85,.86,cos(yaw)*1.05)
	camera.position = focus+direction*165
	camera.look_at(focus); camera.size=zoom

func view_zone(index: int) -> void:
	camera_mode = index
	focus = [Vector3(0,0,-7),Vector3(0,0,-36),Vector3(0,0,-79),Vector3(0,0,46)][clampi(index,0,3)]
	zoom = 125 if index==0 else (43 if index==1 else 86)

func _gui_input(event: InputEvent) -> void:
	if first_person:
		if walk_paused or event.device==InputEvent.DEVICE_ID_EMULATION: return
		if event is InputEventMouseButton and event.button_index==MOUSE_BUTTON_LEFT:
			if event.pressed:
				mouse_move=event.position.x<size.x*.3 and event.position.y>size.y*.5
				mouse_look=not mouse_move
				if mouse_move: _set_stick(event.position)
			else: mouse_move=false; mouse_look=false; move_stick=Vector2.ZERO
		elif event is InputEventMouseMotion:
			if mouse_move: _set_stick(event.position)
			elif mouse_look: turn_look(event.relative)
		accept_event(); return
	if event is InputEventMagnifyGesture:
		zoom = clampf(zoom/event.factor,45,220); accept_event()
	elif event is InputEventMouseButton:
		if event.button_index==MOUSE_BUTTON_WHEEL_UP: zoom=maxf(45,zoom-8)
		elif event.button_index==MOUSE_BUTTON_WHEEL_DOWN: zoom=minf(220,zoom+8)
		elif event.button_index==MOUSE_BUTTON_LEFT:
			if event.pressed: drag_start=event.position; dragged=false
			elif not dragged: _pick(event.position)
	elif event is InputEventMouseMotion and event.button_mask&MOUSE_BUTTON_MASK_LEFT:
		if event.position.distance_to(drag_start)>8: dragged=true
		if dragged:
			focus.x -= event.relative.x*.12; focus.z -= event.relative.y*.12
			focus.x=clampf(focus.x,-100,100); focus.z=clampf(focus.z,-90,70)

func _pick(point: Vector2) -> void:
	var mapped = point / size * Vector2(viewport.size)
	for f in sim.active_flights():
		var projected = camera.unproject_position(plane_position(f)+Vector3(0,2,0))
		if projected.distance_to(mapped)<26:
			flight_tapped.emit(int(f.id)); return
	for i in range(6):
		var projected = camera.unproject_position(Vector3(GATES[i],0,2))
		if projected.distance_to(mapped)<25: gate_tapped.emit(i); return

func enter_walk() -> void:
	if first_person: return
	first_person=true; walk_zone=0; walk_position=WALK_ZONES[0]; look_yaw=PI; look_pitch=-.08
	walk_distance=0; _walk_log_distance=0; reset_walk_input()
	for node in top_static: node.hide()
	for node in walk_static: node.show()
	for sign_node in world_signs:
		if is_instance_valid(sign_node): sign_node.pixel_size=.009
	walk_hud=WalkHUD.new(); walk_hud.world=self
	add_child(walk_hud); walk_hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	walk_changed.emit(true); _update_camera(); _people_clock=1
	print("SKYPORT_WALK entered")
	_log_walk_controls.call_deferred()

func exit_walk() -> void:
	if not first_person: return
	first_person=false; reset_walk_input()
	if is_instance_valid(walk_hud): walk_hud.queue_free()
	for node in top_static: node.show()
	for node in walk_static: node.hide()
	for sign_node in world_signs:
		if is_instance_valid(sign_node): sign_node.pixel_size=.055
	_update_camera(); _people_clock=1; walk_changed.emit(false)
	print("SKYPORT_WALK exited")

func next_walk_zone() -> void:
	walk_zone=(walk_zone+1)%WALK_ZONES.size()
	if walk_zone==5 and sim.transport_level<2: walk_zone=0
	walk_position=WALK_ZONES[walk_zone]; look_yaw=[PI,0,PI,0,0,PI*.5][walk_zone]; look_pitch=-.08
	reset_walk_input(); _update_camera()
	walk_hud.heading.text=WALK_NAMES[walk_zone]+" | اول‌شخص"
	print("SKYPORT_WALK zone ",walk_zone)

func reset_walk_input() -> void:
	move_stick=Vector2.ZERO; move_touch=-1; look_touch=-1; mouse_move=false; mouse_look=false

func turn_look(relative: Vector2) -> void:
	look_yaw=wrapf(look_yaw-relative.x*.004,-PI,PI)
	look_pitch=clampf(look_pitch-relative.y*.003,-1.15,1.15)

func _set_stick(point: Vector2) -> void:
	move_stick=((point-Vector2(108,size.y-108))/58).limit_length(1)

func _step_walk(delta: float) -> void:
	if walk_paused: reset_walk_input(); return
	var keys=Vector2(float(Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT))-float(Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT)),float(Input.is_physical_key_pressed(KEY_S) or Input.is_physical_key_pressed(KEY_DOWN))-float(Input.is_physical_key_pressed(KEY_W) or Input.is_physical_key_pressed(KEY_UP)))
	var motion=WalkMath.movement(move_stick+keys,look_yaw,delta)
	var next=walker.move_circle(walk_position,motion)
	walk_distance+=next.distance_to(walk_position); walk_position=next
	if walk_distance-_walk_log_distance>=.25:
		_walk_log_distance=walk_distance
		print("SKYPORT_WALK moved ",snappedf(walk_distance,.01))

func _input(event: InputEvent) -> void:
	if not first_person or walk_paused: return
	if event is InputEventScreenTouch:
		if event.device==InputEvent.DEVICE_ID_EMULATION: return
		var point=get_global_transform_with_canvas().affine_inverse()*event.position
		if event.pressed:
			if point.y<90: return
			if point.x<size.x*.3 and point.y>size.y*.5 and move_touch==-1:
				move_touch=event.index; _set_stick(point)
			elif look_touch==-1: look_touch=event.index
		else:
			if event.index!=move_touch and event.index!=look_touch: return
			if event.index==move_touch: move_touch=-1; move_stick=Vector2.ZERO
			if event.index==look_touch: look_touch=-1
		get_viewport().set_input_as_handled()
	elif event is InputEventScreenDrag:
		if event.device==InputEvent.DEVICE_ID_EMULATION: return
		var point=get_global_transform_with_canvas().affine_inverse()*event.position
		if event.index==move_touch: _set_stick(point)
		elif event.index==look_touch:
			turn_look(event.relative); print("SKYPORT_WALK looked")
		else: return
		get_viewport().set_input_as_handled()

func _log_walk_controls() -> void:
	if not is_inside_tree() or not first_person: return
	var tree=get_tree()
	await tree.process_frame
	if not is_inside_tree() or not first_person: return
	await tree.process_frame
	if not is_inside_tree() or not first_person or not is_instance_valid(walk_hud): return
	for item in [["walk_exit",walk_hud.exit_button],["walk_zone",walk_hud.next_button]]:
		var at=get_viewport().get_screen_transform()*item[1].get_global_rect().get_center()
		print("SKYPORT_CONTROL ",item[0]," ",roundi(at.x)," ",roundi(at.y))

func _architectural_detail() -> void:
	Kit.instance(scene,BoxMesh.new(),Vector3(0,.54,-45),Vector3(192,.035,56),Kit.surface("stone"))
	Kit.instance(scene,BoxMesh.new(),Vector3(0,.73,-81),Vector3(241,.035,15.7),Kit.surface("asphalt"))
	Kit.instance(scene,BoxMesh.new(),Vector3(0,.48,43),Vector3(219,.025,14.8),Kit.surface("asphalt"))
	var steel=Kit.pbr(Color("a5b7bb"),.27,.8)
	var wood=Kit.surface("wood")
	var white=Kit.pbr(Color("edece2"),.4,.1)
	for x in range(-90,94,12):
		Kit.instance(scene,Kit.wheel_mesh(),Vector3(x,4,-69),Vector3(.34,8,.34),steel)
		Kit.instance(scene,Kit.rounded_box(),Vector3(x,8,-67),Vector3(.24,.28,10),white)
	# Curbside glass-and-steel canopy, repeated slats, inset luminaires.
	for x in range(-94,98,4): Kit.instance(scene,Kit.rounded_box(),Vector3(x,7.5,-68),Vector3(.12,.20,9),wood)
	for x in range(-84,90,12):
		Kit.instance(scene,Kit.rounded_box(),Vector3(x,7.35,-67),Vector3(3,.07,.18),Kit.pbr(Color("fff5d8"),.2))
	for route in ROUTE_X:
		var x=float(ROUTE_X[route])
		queue_signs[route]=sign3d(scene,Vector3(x,4,-69),"",25)
		for lane in range(5):
			for j in range(4):
				var at=Vector3(x-.55+lane*1.05,1.55,-70+j*1.65)
				Kit.instance(scene,Kit.wheel_mesh(),at+Vector3(0,-.4,0),Vector3(.09,1.3,.09),steel)
				Kit.instance(scene,Kit.wheel_mesh(),at+Vector3(0,-1,0),Vector3(.34,.08,.34),steel)
				if j<3: Kit.instance(scene,Kit.rounded_box(),at+Vector3(0,.15,.825),Vector3(.045,.12,1.65),Kit.pbr(Color("284d68")))
	# Proper seat pads, wood counter surfaces and illuminated display panels.
	for x in range(-72,80,12):
		for row in range(2):
			for seat in range(4): Kit.instance(scene,Kit.rounded_box(4),Vector3(x-2.6+seat*1.7,1.57,-60-row*3),Vector3(1.5,.19,1.35),Kit.pbr(Color("436579"),.65))
	for i in range(8):
		Kit.instance(scene,Kit.rounded_box(),Vector3(-68+i*18,1.62,-32),Vector3(5.3,.12,2.3),wood)
		var glass=Kit.pbr(Color("5b8791"),.2,.38)
		Kit.instance(scene,Kit.rounded_box(),Vector3(-68+i*18,2.3,-32),Vector3(4,.9,.075),glass)
	# Repeated facade mullions and window ribbons make the skyline architectural.
	for i in range(20):
		var x=-130+i*14; var height=7+(i*13)%20; var z=-122-(i%3)*7
		for y in range(3,height,3):
			Kit.instance(scene,Kit.rounded_box(),Vector3(x,y,z+4.56),Vector3(7.6,1.5,.10),Kit.pbr(Color("284a62"),.18,.45))
			for dx in [-2,0,2]: Kit.instance(scene,Kit.rounded_box(),Vector3(x+dx,y,z+4.65),Vector3(.10,1.6,.12),steel)

func set_quality(enabled: bool) -> void:
	high_quality=enabled
	if not is_instance_valid(viewport): return
	viewport.msaa_3d=Viewport.MSAA_4X if enabled else Viewport.MSAA_2X
	if is_instance_valid(sunlight): sunlight.shadow_enabled=enabled

func _fa_digits(text: String) -> String:
	for digit in range(10): text=text.replace(str(digit),"۰۱۲۳۴۵۶۷۸۹"[digit])
	return text

func queue_position(route: String, rank: int) -> Vector3:
	# Pure coordinates can be verified even with Godot's headless dummy renderer.
	var lane=floori(float(rank)/8.0)
	var along=rank%8 if lane%2==0 else 7-rank%8
	return Vector3(float(ROUTE_X.get(route,0))+lane*1.05,6.0 if route=="metro" else 0.0,(-92.0 if route=="metro" else -70.0)+along*.70)
