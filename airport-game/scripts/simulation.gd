class_name AirportSimulation
extends RefCounted
## Pure deterministic airport model. No scene-tree/UI dependency; exercised in CI.
signal changed
signal event(message: String, kind: String)

const SAVE_VERSION = 1
const SAVE_PATH = "user://skyport_v1.json"
const SERVICE_NAMES = ["fuel", "bags", "catering"]
const DURATIONS = {"fuel": 20.0, "bags": 16.0, "catering": 14.0}
const CITIES = ["DUBAI", "ISTANBUL", "DOHA", "MUSCAT", "ATHENS", "BAKU", "TEHRAN", "ROME", "VIENNA", "TASHKENT"]
const COLORS = ["48dbc4", "ffba70", "89a9ff", "ef91aa"]

var cash: int = 3600
var reputation: float = 92.0
var day: int = 1
var elapsed: float = 0.0
var spawned: int = 0
var completed: int = 0
var diverted: int = 0
var earned: int = 0
var served: int = 0
var total_completed: int = 0
var total_passengers: int = 0
var gates: int = 3
var fleet: int = 1
var terminal: int = 1
var runway_level: int = 1
var flights: Array = []
var next_spawn: float = 6.0
var runway_id: int = -1
var selected_id: int = -1
var selected_gate: int = -1
var shift_over: bool = false
var contracts_claimed: Array = []
var rng = RandomNumberGenerator.new()
var last_error: String = ""
var ledger: Array = []
var _notify_clock: float = 0.0

func _init(seed_value: int = 0) -> void:
	if seed_value == 0:
		rng.randomize()
	else:
		rng.seed = seed_value

func target_flights() -> int:
	return mini(7 + day, 16)

func target_completed() -> int:
	return maxi(target_flights() - 2, 1)

func gate_owner(gate: int) -> int:
	for f in flights:
		if int(f.gate) == gate and f.state not in ["departed", "diverted"]:
			return int(f.id)
	return -1

func first_free_gate() -> int:
	for i in range(gates):
		if gate_owner(i) == -1:
			return i
	return -1

func flight(id: int) -> Dictionary:
	for f in flights:
		if int(f.id) == id:
			return f
	return {}

func active_flights() -> Array:
	return flights.filter(func(f): return f.state not in ["departed", "diverted"])

func incoming() -> Array:
	return flights.filter(func(f): return f.state == "holding")

func runway_name() -> String:
	if runway_id == -1:
		return "CLEAR"
	var f = flight(runway_id)
	return str(f.get("code", "RESERVED"))

func service_capacity() -> int:
	return fleet

func service_busy(service: String) -> int:
	var count = 0
	for f in flights:
		if float(f.services.get(service, 0.0)) > 0.0:
			count += 1
	return count

func reset_game() -> void:
	cash = 3600; reputation = 92.0; day = 1; elapsed = 0.0
	spawned = 0; completed = 0; diverted = 0; earned = 0; served = 0
	total_completed = 0; total_passengers = 0; gates = 3; fleet = 1
	terminal = 1; runway_level = 1; flights.clear(); next_spawn = 6.0
	runway_id = -1; selected_id = -1; selected_gate = -1; shift_over = false
	contracts_claimed.clear(); ledger.clear()
	changed.emit()

func spawn_flight() -> int:
	if spawned >= target_flights() or shift_over:
		return -1
	spawned += 1
	var id = day * 100 + spawned
	var wide = day >= 3 and spawned % 3 == 0
	var f = {
		"id": id, "code": ["SK", "NX", "AV", "OC"][spawned % 4] + str(200 + day * 10 + spawned),
		"city": CITIES[rng.randi_range(0, CITIES.size() - 1)],
		"model": "A330" if wide else ["A320", "B737", "E190"][spawned % 3],
		"pax": rng.randi_range(210, 285) if wide else rng.randi_range(90, 168),
		"color": COLORS[spawned % COLORS.size()], "wide": wide,
		"state": "holding", "gate": -1, "progress": 0.0,
		"patience": 190.0, "ground_time": 0.0, "late": false,
		"services": {"fuel": 0.0, "bags": 0.0, "catering": 0.0},
		"reward": rng.randi_range(780, 1050) if wide else rng.randi_range(440, 650)
	}
	flights.append(f)
	if selected_id == -1:
		selected_id = id
	event.emit(str(f.code) + " inbound from " + str(f.city), "arrival")
	changed.emit()
	return id

func reject(message: String) -> bool:
	last_error = message
	event.emit(message, "warning")
	return false

func clear_to_land(id: int, gate: int = -1) -> bool:
	var f = flight(id)
	if f.is_empty() or f.state != "holding":
		return reject("Select an inbound flight first.")
	if runway_id != -1:
		return reject("Runway reserved by " + runway_name() + ". Wait for clearance.")
	if gate == -1:
		gate = first_free_gate()
	if gate < 0 or gate >= gates or gate_owner(gate) != -1:
		return reject("No available stand. Depart a ready aircraft or open a gate.")
	f.gate = gate
	f.state = "landing"
	f.progress = 0.0
	runway_id = id
	selected_gate = gate
	event.emit(str(f.code) + " cleared to land. Stand A" + str(gate + 1) + " reserved.", "success")
	changed.emit()
	return true

func start_service(id: int, service: String) -> bool:
	var f = flight(id)
	if f.is_empty() or f.state != "gate" or service not in SERVICE_NAMES:
		return reject("Aircraft must be parked at a stand.")
	if float(f.services[service]) != 0.0:
		return false
	if service_busy(service) >= service_capacity():
		return reject(service.capitalize() + " crew busy. Upgrade the fleet or wait.")
	f.services[service] = float(DURATIONS[service]) * (1.2 if f.wide else 1.0) / (1.0 + (fleet - 1) * 0.15)
	changed.emit()
	return true

func service_all(id: int) -> bool:
	var any_started = false
	for service in SERVICE_NAMES:
		if start_service(id, service):
			any_started = true
	return any_started

func clear_departure(id: int) -> bool:
	var f = flight(id)
	if f.is_empty() or f.state != "ready":
		return reject("Complete fuel, baggage and catering before departure.")
	if runway_id != -1:
		return reject("Runway reserved by " + runway_name() + ".")
	f.state = "taxi_out"; f.progress = 0.0
	runway_id = id
	event.emit(str(f.code) + " taxiing for departure.", "success")
	changed.emit()
	return true

func record_cash(amount: int, reason: String) -> void:
	cash += amount
	ledger.push_front({"amount": amount, "reason": reason, "day": day})
	if ledger.size() > 24:
		ledger.resize(24)

func tick(delta: float) -> void:
	if shift_over or delta <= 0.0:
		return
	elapsed += delta
	next_spawn -= delta
	if next_spawn <= 0.0 and spawned < target_flights():
		spawn_flight()
		next_spawn = maxf(29.0, 58.0 - day * 2.0) + rng.randf_range(-4.0, 7.0)
	for f in flights:
		var id = int(f.id)
		match str(f.state):
			"holding":
				f.patience = maxf(0.0, float(f.patience) - delta)
				if float(f.patience) <= 0.0:
					f.state = "diverted"; diverted += 1
					reputation = maxf(0.0, reputation - 7.0)
					record_cash(-120, str(f.code) + " diversion penalty")
					event.emit(str(f.code) + " diverted. Holding time exceeded.", "warning")
			"landing":
				f.progress = float(f.progress) + delta / (12.0 / (1.0 + runway_level * 0.10))
				if float(f.progress) >= 1.0:
					f.state = "taxi_in"; f.progress = 0.0
			"taxi_in":
				f.progress = float(f.progress) + delta / 10.0
				if float(f.progress) >= 1.0:
					f.state = "gate"; f.progress = 0.0; runway_id = -1
					event.emit(str(f.code) + " on stand. Ground crews needed.", "arrival")
			"gate":
				f.ground_time = float(f.ground_time) + delta
				var finished = true
				for service in SERVICE_NAMES:
					var remaining = float(f.services[service])
					if remaining > 0.0:
						remaining -= delta
						f.services[service] = -1.0 if remaining <= 0.0 else remaining
					if float(f.services[service]) >= 0.0:
						finished = false
				if finished:
					f.state = "ready"
					event.emit(str(f.code) + " ready. Request departure clearance.", "success")
			"ready":
				f.ground_time = float(f.ground_time) + delta
			"taxi_out":
				f.progress = float(f.progress) + delta / 10.0
				if float(f.progress) >= 1.0:
					f.state = "takeoff"; f.progress = 0.0
			"takeoff":
				f.progress = float(f.progress) + delta / (10.0 / (1.0 + runway_level * 0.10))
				if float(f.progress) >= 1.0:
					f.state = "departed"; f.gate = -1; runway_id = -1
					completed += 1; total_completed += 1; served += int(f.pax); total_passengers += int(f.pax)
					var reward = int(float(f.reward) * (1.0 + 0.15 * (terminal - 1)) * (0.75 if f.late else 1.0))
					record_cash(reward, str(f.code) + " turnaround")
					earned += reward
					reputation = minf(100.0, reputation + (0.5 if f.late else 2.0))
					event.emit(str(f.code) + " departed. +$" + str(reward), "success")
		if f.state in ["gate", "ready"] and float(f.ground_time) > 110.0 and not f.late:
			f.late = true; reputation = maxf(0.0, reputation - 3.0)
			event.emit(str(f.code) + " delayed. Revenue reduced by 25%.", "warning")
	if spawned >= target_flights() and active_flights().is_empty():
		shift_over = true
		var bonus = 600 if completed >= target_completed() else 150
		record_cash(bonus, "Shift completion bonus")
		event.emit("Shift complete. +$" + str(bonus) + " operations bonus.", "success")
	_notify_clock += delta
	if _notify_clock > 0.25:
		_notify_clock = 0.0
		changed.emit()

func next_day() -> bool:
	if not shift_over:
		return false
	record_cash(-mini(160 + gates * 30 + fleet * 40, maxi(cash, 0)), "Daily operating costs")
	day += 1; elapsed = 0.0; spawned = 0; completed = 0; diverted = 0
	earned = 0; served = 0; flights.clear(); next_spawn = 4.0; runway_id = -1
	selected_id = -1; selected_gate = -1; shift_over = false; contracts_claimed.clear()
	changed.emit()
	return true

func upgrade_cost(kind: String) -> int:
	match kind:
		"gate": return 1200 + (gates - 3) * 850
		"fleet": return fleet * 1800
		"terminal": return terminal * 1600
		"runway": return runway_level * 1400
	return 0

func upgrade_maxed(kind: String) -> bool:
	match kind:
		"gate": return gates >= 6
		"fleet": return fleet >= 3
		"terminal": return terminal >= 4
		"runway": return runway_level >= 3
	return true

func buy_upgrade(kind: String) -> bool:
	if upgrade_maxed(kind): return reject("Upgrade fully developed.")
	var cost = upgrade_cost(kind)
	if cash < cost: return reject("Insufficient funds. Complete more turnarounds.")
	match kind:
		"gate": gates += 1
		"fleet": fleet += 1
		"terminal": terminal += 1
		"runway": runway_level += 1
		_: return false
	record_cash(-cost, kind.capitalize() + " upgrade")
	event.emit(kind.capitalize() + " upgraded.", "success")
	changed.emit()
	return true

func contract_progress(index: int) -> int:
	match index:
		0: return completed
		1: return served
		2: return int(reputation)
	return 0

func contract_goal(index: int) -> int:
	return [3, 600, 96][clampi(index, 0, 2)]

func claim_contract(index: int) -> bool:
	if index not in [0, 1, 2] or index in contracts_claimed: return false
	if contract_progress(index) < contract_goal(index): return false
	contracts_claimed.append(index)
	record_cash([250, 400, 300][index], "Operations contract")
	changed.emit()
	return true

func serialize() -> Dictionary:
	return {"version": SAVE_VERSION, "cash": cash, "reputation": reputation, "day": day,
		"elapsed": elapsed, "spawned": spawned, "completed": completed, "diverted": diverted,
		"earned": earned, "served": served, "total_completed": total_completed, "total_passengers": total_passengers,
		"gates": gates, "fleet": fleet, "terminal": terminal, "runway_level": runway_level,
		"flights": flights.duplicate(true), "next_spawn": next_spawn, "runway_id": runway_id,
		"selected_id": selected_id, "selected_gate": selected_gate, "shift_over": shift_over,
		"contracts_claimed": contracts_claimed.duplicate(), "ledger": ledger.duplicate(true)}

func restore(data: Dictionary) -> bool:
	# Validate a complete candidate before changing live state; malformed saves never partially apply.
	if int(data.get("version", -1)) != SAVE_VERSION: return false
	for key in ["cash", "reputation", "day", "elapsed", "spawned", "completed", "diverted", "earned", "served", "total_completed", "total_passengers", "gates", "fleet", "terminal", "runway_level", "next_spawn", "runway_id", "selected_id", "selected_gate"]:
		if typeof(data.get(key)) not in [TYPE_INT, TYPE_FLOAT] or not is_finite(float(data[key])): return false
	if int(data.day) < 1 or int(data.gates) not in range(3, 7) or int(data.fleet) not in range(1, 4): return false
	if int(data.terminal) not in range(1, 5) or int(data.runway_level) not in range(1, 4): return false
	if not data.get("flights") is Array or data.flights.size() > 16: return false
	if not data.get("ledger") is Array or not data.get("contracts_claimed") is Array: return false
	var seen = []
	var occupied = []
	var moving = []
	for f in data.flights:
		if not f is Dictionary: return false
		for key in ["id", "code", "city", "model", "pax", "color", "wide", "state", "gate", "progress", "patience", "ground_time", "late", "services", "reward"]:
			if not f.has(key): return false
		if not f.services is Dictionary: return false
		for key in SERVICE_NAMES:
			if typeof(f.services.get(key)) not in [TYPE_INT, TYPE_FLOAT]: return false
		if int(f.id) in seen: return false
		seen.append(int(f.id))
		if str(f.state) not in ["holding", "landing", "taxi_in", "gate", "ready", "taxi_out", "takeoff", "departed", "diverted"]: return false
		if f.state in ["landing", "taxi_in", "taxi_out", "takeoff"]: moving.append(int(f.id))
		if f.state not in ["holding", "departed", "diverted"]:
			if int(f.gate) < 0 or int(f.gate) >= int(data.gates) or int(f.gate) in occupied: return false
			occupied.append(int(f.gate))
	if moving.size() > 1 or (moving.size() == 1 and int(data.runway_id) != moving[0]): return false
	if moving.is_empty() and int(data.runway_id) != -1: return false
	cash = int(data.cash); reputation = clampf(float(data.reputation), 0, 100); day = int(data.day)
	elapsed = float(data.elapsed); spawned = int(data.spawned); completed = int(data.completed)
	diverted = int(data.diverted); earned = int(data.earned); served = int(data.served)
	total_completed = int(data.total_completed); total_passengers = int(data.total_passengers)
	gates = int(data.gates); fleet = int(data.fleet); terminal = int(data.terminal); runway_level = int(data.runway_level)
	flights = data.flights.duplicate(true); next_spawn = float(data.next_spawn); runway_id = int(data.runway_id)
	selected_id = int(data.selected_id); selected_gate = int(data.selected_gate); shift_over = bool(data.get("shift_over", false))
	contracts_claimed = data.contracts_claimed.duplicate(); ledger = data.ledger.duplicate(true)
	changed.emit()
	return true

func save_game() -> bool:
	var tmp = FileAccess.open(SAVE_PATH + ".tmp", FileAccess.WRITE)
	if tmp == null: return false
	tmp.store_string(JSON.stringify(serialize()))
	tmp.flush(); tmp.close()
	# Preserve a known-good snapshot if the process is interrupted during replacement.
	if FileAccess.file_exists(SAVE_PATH):
		DirAccess.copy_absolute(SAVE_PATH, SAVE_PATH + ".bak")
	return DirAccess.rename_absolute(SAVE_PATH + ".tmp", SAVE_PATH) == OK

func load_game() -> bool:
	for path in [SAVE_PATH, SAVE_PATH + ".bak"]:
		if not FileAccess.file_exists(path): continue
		var parsed = JSON.parse_string(FileAccess.get_file_as_string(path))
		if parsed is Dictionary and restore(parsed): return true
	return false
