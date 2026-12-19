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
	game._start_game(true)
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
	game.confirm_reset()
	check(is_instance_valid(game.overlay),"Reset requires confirmation")
	game.close_modal()
	game.show_title()
	await process_frame
	check(not game.is_playing,"Return to title succeeds")
	print("SKYPORT_UI_TESTS: ",failures," failures")
	quit(1 if failures>0 else 0)
