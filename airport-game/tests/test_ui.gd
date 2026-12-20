extends SceneTree
var failures: int = 0

func check(value: bool, message: String) -> void:
	if not value:
		failures+=1
		printerr("UI TEST FAILED: ",message)

func _initialize() -> void:
	call_deferred("run_test")

func run_test() -> void:
	var game=load("res://scenes/main.tscn").instantiate()
	root.add_child(game)
	await process_frame
	check(not game.is_playing,"Title screen loads")
	check(game.layout_direction==Control.LAYOUT_DIRECTION_RTL,"Entire UI is RTL")
	check(game.theme.default_font.resource_path.ends_with("Vazirmatn-Regular.ttf"),"Vazirmatn is the default font")
	check(game.theme.default_font.has_char(0x06CC),"Font includes Persian Yeh")
	var rtl_label=game.label("آزمایش راست‌چین")
	check(rtl_label.horizontal_alignment==HORIZONTAL_ALIGNMENT_LEFT,"Logical start alignment mirrors to physical right in RTL")
	rtl_label.free()
	check(not quit_on_go_back,"Android Back must not exit before modal handling")
	game._start_game(true)
	game.notification(Node.NOTIFICATION_WM_GO_BACK_REQUEST)
	check(not is_instance_valid(game.overlay),"Android Back closes tutorial without leaving game")
	game.notification(Node.NOTIFICATION_WM_GO_BACK_REQUEST)
	check(is_instance_valid(game.overlay),"Android Back pauses active play")
	game.close_modal()
	game.sim.reset_game()
	var id=game.sim.spawn_flight()
	game.select_flight(id)
	check(not game.dispatch_button.disabled,"Landing action available")
	game.dispatch_button.pressed.emit()
	await process_frame
	check(game.sim.flight(id).state=="landing","Actual landing UI dispatches simulation action")
	for i in range(240): game.sim.tick(.1)
	game._update_ui(true)
	check(game.service_buttons.size()==3,"All service actions rendered")
	game.dispatch_button.pressed.emit()
	await process_frame
	for i in range(220): game.sim.tick(.1)
	game._update_ui(true)
	check(game.sim.flight(id).state=="ready","UI service command makes aircraft ready")
	game.dispatch_button.pressed.emit()
	await process_frame
	for i in range(240): game.sim.tick(.1)
	check(game.sim.flight(id).state=="departed","Full gameplay loop through real UI")
	for callback in ["show_help","show_upgrades","show_contracts","show_accounts","show_settings","show_pause"]:
		game.call(callback)
		await process_frame
		check(is_instance_valid(game.overlay),callback+" opens")
		game.close_modal()
		await process_frame
		check(not is_instance_valid(game.overlay),callback+" closes")
	game.show_upgrades("aircraft")
	await process_frame
	check(is_instance_valid(game.overlay),"Aircraft upgrade category opens")
	game.close_modal()
	game.world.view_zone(1)
	check(game.world.camera_mode==1,"3D terminal inspection camera works")
	check(game.world.viewport.own_world_3d,"Game renders real isolated 3D world")
	check(game.world.viewport.msaa_3d==Viewport.MSAA_4X and game.world.sunlight.shadow_enabled,"High quality enables antialiasing and shadows")
	game.world.set_quality(false)
	check(game.world.viewport.msaa_3d==Viewport.MSAA_2X and not game.world.sunlight.shadow_enabled,"Light mode reduces AA and disables shadow cost")
	game.world.set_quality(true)
	check(game.world.extra_people.size()==8 and game.world.passenger_body.multimesh.mesh is CapsuleMesh,"Smooth characters have face, hair and footwear instances")
	game.world.view_zone(2)
	check(game.world.camera_mode==2,"Transport camera works")
	var old_batches=game.sim.passenger_batches; var old_transit=game.sim.transit
	var test_flow=preload("res://scripts/transit_flow.gd").new()
	var oldest={"flight":101,"index":0,"gate":0,"count":2,"route":"taxi","stage":"curb","time":0.0,"duration":1.0}
	var newer=oldest.duplicate(); newer.index=1
	test_flow.enqueue(oldest); test_flow.enqueue(newer)
	game.sim.passenger_batches=[newer,oldest]; game.sim.transit=test_flow
	game.world._draw_people()
	check(game.world.passenger_body.multimesh.visible_instance_count==4,"Queue renderer expands logical waiting passengers, not one decorative batch actor")
	var front=game.world.passenger_body.multimesh.get_instance_transform(0).origin
	var next=game.world.passenger_body.multimesh.get_instance_transform(1).origin
	check(next.z>front.z and is_equal_approx(next.x,front.x),"Visible people form a spaced ordered line")
	test_flow.tick(3,game.sim.passenger_batches,false); game.world._draw_people()
	check(game.world.passenger_body.multimesh.visible_instance_count==4,"Assigned passengers remain visible while walking to vehicle door")
	test_flow.tick(4,game.sim.passenger_batches,false); game.world._draw_people()
	check(game.world.passenger_body.multimesh.visible_instance_count==0,"Boarded people disappear inside moving vehicle, not stand in road")
	game.sim.passenger_batches=old_batches; game.sim.transit=old_transit
	var parent_before=game.world.get_parent()
	game.world.enter_walk()
	await process_frame
	check(game.world.first_person and not game.shell.visible,"First-person uses fullscreen world, hides management panels")
	check(game.world.camera.projection==Camera3D.PROJECTION_PERSPECTIVE,"First-person is a real perspective camera")
	check(not game.world.walker.blocked(game.world.walk_position),"Visitor spawns outside obstacles")
	check(game.world.walker.blocked(Vector2(0,-17)),"Rendered front wall blocks visitor")
	check(not game.world.walker.blocked(Vector2(-23,-17)),"Visible terminal doorway is walkable")
	var start=game.world.walk_position
	game.world.move_stick=Vector2(0,-1); game.world._step_walk(.1)
	check(game.world.walk_position.distance_to(start)>.1,"Virtual joystick drives analytic walking")
	game.world.turn_look(Vector2(70,-4000))
	check(game.world.look_yaw!=0 and absf(game.world.look_pitch)<=1.15,"Touch look rotates and clamps pitch")
	game.world.walk_paused=true; var frozen=game.world.walk_position
	game.world._step_walk(.1)
	check(game.world.walk_position==frozen and game.world.move_stick==Vector2.ZERO,"Pause clears movement and freezes visitor")
	game.world.walk_paused=false
	game.world.next_walk_zone()
	check(game.world.walk_zone==1,"Visitor can move to passport inspection checkpoint")
	game.notification(Node.NOTIFICATION_WM_GO_BACK_REQUEST)
	check(not game.world.first_person and game.shell.visible and game.world.get_parent()==parent_before,"Android Back restores exact management container")
	game.world.enter_walk(); game.world.exit_walk()
	check(game.world.camera.projection==Camera3D.PROJECTION_ORTHOGONAL,"Repeated perspective/overview switches preserve camera")
	game.confirm_reset()
	check(is_instance_valid(game.overlay),"Reset requires confirmation")
	game.close_modal()
	game.show_title()
	await process_frame
	check(not game.is_playing,"Return to title succeeds")
	# Let pending UI telemetry and queued 3D resources drain before engine shutdown.
	for i in range(4): await process_frame
	game.queue_free()
	for i in range(3): await process_frame
	print("SKYPORT_UI_TESTS: ",failures," failures")
	quit(1 if failures>0 else 0)
