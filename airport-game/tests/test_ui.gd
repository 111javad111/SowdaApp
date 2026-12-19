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
	game.world.view_zone(2)
	check(game.world.camera_mode==2,"Transport camera works")
	game.confirm_reset()
	check(is_instance_valid(game.overlay),"Reset requires confirmation")
	game.close_modal()
	game.show_title()
	await process_frame
	check(not game.is_playing,"Return to title succeeds")
	print("SKYPORT_UI_TESTS: ",failures," failures")
	quit(1 if failures>0 else 0)
