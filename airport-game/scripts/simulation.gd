class_name AirportSimulation
extends RefCounted
## Pure deterministic airport model. No scene-tree/UI dependency; exercised in CI.
signal changed
signal event(message: String, kind: String)

const Transit=preload("res://scripts/transit_flow.gd")
var transit=Transit.new()
const SAVE_VERSION = 1
const SAVE_PATH = "user://skyport_v1.json"
const SERVICE_NAMES = ["fuel", "bags", "catering"]
const DURATIONS = {"fuel": 20.0, "bags": 16.0, "catering": 14.0}
const CITIES = ["دبی", "استانبول", "دوحه", "مسقط", "آتن", "باکو", "تهران", "رم", "وین", "تاشکند"]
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
# Version-one saves remain compatible; all new fields have validated defaults.
var auto_ops: bool = false
var runways: int = 1
var runway2_id: int = -1
var aircraft_engine: int = 1
var aircraft_cabin: int = 1
var passport_level: int = 1
var baggage_level: int = 1
var transport_level: int = 1
var passenger_batches: Array = []
var passengers_exited: int = 0
var transport_counts: Dictionary = {"taxi": 0, "metro": 0, "minibus": 0, "bus":0}
const CHAPTERS = ["فرودگاه ساحلی", "دروازهٔ منطقه", "ترمینال بین‌المللی", "شهر فرودگاهی", "قطب آسمان"]
const UPGRADE_NAMES = {"gate":"جایگاه هواپیما", "fleet":"ناوگان خدمات", "terminal":"ساختمان ترمینال", "runway":"تجهیزات باند", "second_runway":"باند دوم", "engine":"موتور هواپیما", "cabin":"کابین هواپیما", "passport":"گذرنامه", "baggage":"تسمهٔ بار", "transport":"ایستگاه مترو"}

func chapter() -> int:
	return mini(1 + total_completed / 6, 5)

func free_runway() -> int:
	if runway_id == -1: return 0
	if runways == 2 and runway2_id == -1: return 1
	return -1

func reserve_runway(f: Dictionary) -> void:
	var index = free_runway()
	f["runway"] = index
	if index == 0: runway_id = int(f.id)
	else: runway2_id = int(f.id)

func release_runway(id: int) -> void:
	if runway_id == id: runway_id = -1
	if runway2_id == id: runway2_id = -1

func passenger_count(stage: String) -> int:
	var count = 0
	for batch in passenger_batches:
		if batch.stage == stage:
			count += int(batch.get("remaining",batch.count)) if stage=="transport_queue" else (int(batch.get("in_transit",batch.count)) if stage=="transport" else int(batch.count))
	return count

func create_passengers(f: Dictionary) -> void:
	# Twelve visible groups, with exact logical passenger counts, not hundreds of nodes.
	var left = int(f.pax)
	for i in range(12):
		var amount = ceili(float(left) / (12 - i))
		left -= amount
		passenger_batches.append({"flight":int(f.id), "gate":int(f.gate), "index":i, "count":amount,
			"stage":"deplane", "time":-float(i)*0.6, "duration":6.0, "route":"", "remaining":amount,"arrived":0,"in_transit":0,"ticket":0})

func tick_passengers(delta: float) -> void:
	var passport_busy = 0
	for batch in passenger_batches:
		if batch.stage == "passport": passport_busy += 1
	for batch in passenger_batches:
		var stage = str(batch.stage)
		if stage in ["exited","transport","transport_queue"]: continue
		if stage == "passport_queue":
			if passport_busy >= passport_level * 2: continue
			passport_busy += 1; batch.stage = "passport"; batch.time = 0.0; batch.duration = 3.0
		elif stage == "baggage_wait":
			var f = flight(int(batch.flight))
			if not f.is_empty() and float(f.services.bags) >= 0.0: continue
			batch.stage = "baggage"; batch.time = 0.0; batch.duration = 5.0 / baggage_level
		batch.time = float(batch.time) + delta
		if float(batch.time) < float(batch.duration): continue
		batch.time = 0.0
		match str(batch.stage):
			"deplane": batch.stage = "passport_queue"; batch.duration = 1.0
			"passport":
				batch.stage = "baggage_wait"; batch.duration = 1.0
				print("SKYPORT_PASSENGER passport")
			"baggage":
				batch.stage = "curb"; batch.duration = 7.0
				var routes = ["taxi", "minibus", "bus", "metro"] if transport_level >= 2 else ["taxi", "minibus", "bus"]
				batch.route = routes[int(batch.index) % routes.size()]
				print("SKYPORT_PASSENGER baggage")
			"curb": transit.enqueue(batch)
	for arrival in transit.tick(delta,passenger_batches,transport_level>=2):
		passengers_exited+=int(arrival.amount)
		transport_counts[arrival.route]=int(transport_counts.get(arrival.route,0))+int(arrival.amount)
		print("SKYPORT_PASSENGER exited ",arrival.route)
	# Keep completed batches only until aircraft leave; renderers remove their nodes immediately.
	passenger_batches = passenger_batches.filter(func(b): return b.stage != "exited" or flight(int(b.flight)).get("state", "departed") != "departed")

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
		return "آزاد"
	var f = flight(runway_id)
	return str(f.get("code", "رزرو"))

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
	auto_ops = false; runways = 1; runway2_id = -1
	aircraft_engine = 1; aircraft_cabin = 1; passport_level = 1; baggage_level = 1; transport_level = 1
	passenger_batches.clear(); passengers_exited = 0
	transport_counts = {"taxi":0, "metro":0, "minibus":0, "bus":0}
	transit=Transit.new()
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
		"runway": 0, "patience": 190.0, "ground_time": 0.0, "late": false,
		"services": {"fuel": 0.0, "bags": 0.0, "catering": 0.0},
		"reward": rng.randi_range(780, 1050) if wide else rng.randi_range(440, 650)
	}
	flights.append(f)
	if selected_id == -1:
		selected_id = id
	event.emit(str(f.code) + " ورودی از " + str(f.city), "arrival")
	changed.emit()
	return id

func reject(message: String) -> bool:
	last_error = message
	event.emit(message, "warning")
	return false

func clear_to_land(id: int, gate: int = -1) -> bool:
	var f = flight(id)
	if f.is_empty() or f.state != "holding":
		return reject("ابتدا یک پرواز ورودی انتخاب کنید.")
	if free_runway() == -1:
		return reject("باند در اختیار پرواز " + runway_name() + " است؛ منتظر آزاد شدن باند بمانید.")
	if gate == -1:
		gate = first_free_gate()
	if gate < 0 or gate >= gates or gate_owner(gate) != -1:
		return reject("جایگاه خالی نداریم؛ یک هواپیما را اعزام کنید یا جایگاه بسازید.")
	f.gate = gate
	f.state = "landing"
	f.progress = 0.0
	reserve_runway(f)
	selected_gate = gate
	event.emit(str(f.code) + " مجوز فرود گرفت؛ جایگاه " + str(gate + 1) + " رزرو شد.", "success")
	changed.emit()
	return true

func start_service(id: int, service: String) -> bool:
	var f = flight(id)
	if f.is_empty() or f.state != "gate" or service not in SERVICE_NAMES:
		return reject("هواپیما باید در جایگاه پارک باشد.")
	if float(f.services[service]) != 0.0:
		return false
	if service_busy(service) >= service_capacity():
		return reject(str({"fuel":"گروه سوخت", "bags":"گروه بار", "catering":"گروه پذیرایی"}.get(service,service)) + " مشغول است؛ ناوگان خدمات را ارتقا دهید.")
	f.services[service] = float(DURATIONS[service]) * (1.2 if f.wide else 1.0) / (1.0 + (fleet - 1) * 0.15 + (baggage_level - 1) * (0.25 if service == "bags" else 0.0))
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
		return reject("خدمات سوخت، بار و پذیرایی باید کامل شوند.")
	if free_runway() == -1:
		return reject("باند در اختیار پرواز " + runway_name() + ".")
	f.state = "taxi_out"; f.progress = 0.0
	reserve_runway(f)
	event.emit(str(f.code) + " به‌سوی باند حرکت می‌کند.", "success")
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
	if auto_ops:
		# Departures get priority so automatic arrivals cannot starve ready aircraft.
		for f in active_flights():
			if f.state == "ready" and free_runway() != -1:
				clear_departure(int(f.id)); print("SKYPORT_AUTO taxi_out")
		for f in active_flights():
			if f.state == "holding" and free_runway() != -1 and first_free_gate() != -1:
				clear_to_land(int(f.id)); print("SKYPORT_AUTO landing")
			elif f.state == "gate":
				for service in SERVICE_NAMES:
					if float(f.services[service]) == 0.0 and service_busy(service) < service_capacity(): start_service(int(f.id),service)
	tick_passengers(delta)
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
					record_cash(-120, str(f.code) + " ـ جریمهٔ انحراف")
					event.emit(str(f.code) + " به فرودگاه دیگری رفت؛ زمان انتظار تمام شد.", "warning")
			"landing":
				f.progress = float(f.progress) + delta / (12.0 / (1.0 + runway_level * 0.10 + (aircraft_engine - 1) * 0.15))
				if float(f.progress) >= 1.0:
					f.state = "taxi_in"; f.progress = 0.0
			"taxi_in":
				f.progress = float(f.progress) + delta / 10.0
				if float(f.progress) >= 1.0:
					f.state = "gate"; f.progress = 0.0; release_runway(id)
					create_passengers(f)
					event.emit(str(f.code) + " در جایگاه است؛ خدمات زمینی لازم است.", "arrival")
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
					event.emit(str(f.code) + " آمادهٔ پرواز است.", "success")
			"ready":
				f.ground_time = float(f.ground_time) + delta
			"taxi_out":
				f.progress = float(f.progress) + delta / 10.0
				if float(f.progress) >= 1.0:
					f.state = "takeoff"; f.progress = 0.0
			"takeoff":
				f.progress = float(f.progress) + delta / (10.0 / (1.0 + runway_level * 0.10 + (aircraft_engine - 1) * 0.15))
				if float(f.progress) >= 1.0:
					f.state = "departed"; f.gate = -1; release_runway(id)
					completed += 1; total_completed += 1; served += int(f.pax); total_passengers += int(f.pax)
					var reward = int(float(f.reward) * (1.0 + 0.15 * (terminal - 1) + 0.12 * (aircraft_cabin - 1)) * (0.75 if f.late else 1.0))
					record_cash(reward, str(f.code) + " ـ درآمد پرواز")
					earned += reward
					reputation = minf(100.0, reputation + (0.5 if f.late else 2.0))
					event.emit(str(f.code) + " پرواز کرد؛ درآمد: " + str(reward), "success")
		if f.state in ["gate", "ready"] and float(f.ground_time) > 110.0 and not f.late:
			f.late = true; reputation = maxf(0.0, reputation - 3.0)
			event.emit(str(f.code) + " تأخیر دارد؛ درآمد ۲۵٪ کاهش یافت.", "warning")
	if spawned >= target_flights() and active_flights().is_empty() and passenger_batches.is_empty():
		shift_over = true
		var bonus = 600 if completed >= target_completed() else 150
		record_cash(bonus, "پاداش پایان شیفت")
		event.emit("شیفت تمام شد؛ پاداش: " + str(bonus) + " اعتبار", "success")
	_notify_clock += delta
	if _notify_clock > 0.25:
		_notify_clock = 0.0
		changed.emit()

func next_day() -> bool:
	if not shift_over:
		return false
	record_cash(-mini(160 + gates * 30 + fleet * 40, maxi(cash, 0)), "هزینهٔ روزانهٔ فرودگاه")
	day += 1; elapsed = 0.0; spawned = 0; completed = 0; diverted = 0
	earned = 0; served = 0; flights.clear(); next_spawn = 4.0; runway_id = -1; runway2_id = -1
	selected_id = -1; selected_gate = -1; shift_over = false; contracts_claimed.clear()
	changed.emit()
	return true

func upgrade_cost(kind: String) -> int:
	match kind:
		"gate": return 1200 + (gates - 3) * 850
		"fleet": return fleet * 1800
		"terminal": return terminal * 1600
		"runway": return runway_level * 1400
		"second_runway": return 3200
		"engine": return aircraft_engine * 1700
		"cabin": return aircraft_cabin * 1500
		"passport": return passport_level * 900
		"baggage": return baggage_level * 1100
		"transport": return transport_level * 1300
	return 0

func upgrade_maxed(kind: String) -> bool:
	match kind:
		"gate": return gates >= 6
		"fleet": return fleet >= 3
		"terminal": return terminal >= 4
		"runway": return runway_level >= 3
		"second_runway": return runways >= 2
		"engine": return aircraft_engine >= 4
		"cabin": return aircraft_cabin >= 4
		"passport": return passport_level >= 4
		"baggage": return baggage_level >= 3
		"transport": return transport_level >= 2
	return true

func buy_upgrade(kind: String) -> bool:
	if kind == "second_runway" and day < 2 and total_completed < 6: return reject("باند دوم از روز دوم یا پس از شش پرواز باز می‌شود.")
	if upgrade_maxed(kind): return reject("این بخش به بالاترین سطح رسیده است.")
	var cost = upgrade_cost(kind)
	if cash < cost: return reject("اعتبار کافی نیست؛ پروازهای بیشتری انجام دهید.")
	match kind:
		"gate": gates += 1
		"fleet": fleet += 1
		"terminal": terminal += 1
		"runway": runway_level += 1
		"second_runway": runways += 1
		"engine": aircraft_engine += 1
		"cabin": aircraft_cabin += 1
		"passport": passport_level += 1
		"baggage": baggage_level += 1
		"transport": transport_level += 1
		_: return false
	record_cash(-cost, str(UPGRADE_NAMES.get(kind,kind)) + " ـ ارتقا")
	event.emit(str(UPGRADE_NAMES.get(kind,kind)) + " ارتقا یافت.", "success")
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
	record_cash([250, 400, 300][index], "پاداش مأموریت")
	changed.emit()
	return true

func serialize() -> Dictionary:
	return {"version": SAVE_VERSION, "cash": cash, "reputation": reputation, "day": day,
		"elapsed": elapsed, "spawned": spawned, "completed": completed, "diverted": diverted,
		"earned": earned, "served": served, "total_completed": total_completed, "total_passengers": total_passengers,
		"gates": gates, "fleet": fleet, "terminal": terminal, "runway_level": runway_level,
		"flights": flights.duplicate(true), "next_spawn": next_spawn, "runway_id": runway_id,
		"selected_id": selected_id, "selected_gate": selected_gate, "shift_over": shift_over,
		"contracts_claimed": contracts_claimed.duplicate(), "ledger": ledger.duplicate(true),
		"auto_ops":auto_ops, "runways":runways, "runway2_id":runway2_id,
		"aircraft_engine":aircraft_engine, "aircraft_cabin":aircraft_cabin, "passport_level":passport_level,
		"baggage_level":baggage_level, "transport_level":transport_level, "passengers_exited":passengers_exited,
		"passenger_batches":passenger_batches.duplicate(true), "transport_counts":transport_counts.duplicate(), "transit":transit.serialize()}

func restore(data: Dictionary) -> bool:
	# Validate a complete candidate before changing live state; malformed saves never partially apply.
	if int(data.get("version", -1)) != SAVE_VERSION: return false
	for key in ["cash", "reputation", "day", "elapsed", "spawned", "completed", "diverted", "earned", "served", "total_completed", "total_passengers", "gates", "fleet", "terminal", "runway_level", "next_spawn", "runway_id", "selected_id", "selected_gate"]:
		if typeof(data.get(key)) not in [TYPE_INT, TYPE_FLOAT] or not is_finite(float(data[key])): return false
	if int(data.day) < 1 or int(data.gates) not in range(3, 7) or int(data.fleet) not in range(1, 4): return false
	if int(data.terminal) not in range(1, 5) or int(data.runway_level) not in range(1, 4): return false
	if not data.get("flights") is Array or data.flights.size() > 16: return false
	if not data.get("ledger") is Array or not data.get("contracts_claimed") is Array: return false
	var exit_value=data.get("passengers_exited",0)
	if typeof(exit_value) not in [TYPE_INT,TYPE_FLOAT] or not is_finite(float(exit_value)) or float(exit_value)<0: return false
	var seen = []
	var occupied = []
	var moving = []
	var runway_owners = {}
	for key in ["runways", "aircraft_engine", "aircraft_cabin", "passport_level", "baggage_level", "transport_level"]:
		var value = data.get(key,1)
		if typeof(value) not in [TYPE_INT,TYPE_FLOAT] or not is_finite(float(value)) or int(value) < 1 or int(value) > 4: return false
	if int(data.get("runways",1)) > 2 or int(data.get("baggage_level",1)) > 3 or int(data.get("transport_level",1)) > 2: return false
	if not data.get("passenger_batches",[]) is Array or data.get("passenger_batches",[]).size() > 192: return false
	if not data.get("transport_counts",{}) is Dictionary: return false
	for route in Transit.ROUTES:
		var value = data.get("transport_counts",{}).get(route,0)
		if typeof(value) not in [TYPE_INT,TYPE_FLOAT] or not is_finite(float(value)) or float(value) < 0: return false
	for batch in data.get("passenger_batches",[]):
		if not batch is Dictionary: return false
		for key in ["flight","gate","index","count","time","duration"]:
			if typeof(batch.get(key)) not in [TYPE_INT,TYPE_FLOAT] or not is_finite(float(batch[key])): return false
		if int(batch.gate) not in range(6) or int(batch.index) not in range(12) or int(batch.count)<1 or float(batch.duration)<=0: return false
		if batch.get("stage", "") not in ["deplane","passport_queue","passport","baggage_wait","baggage","curb","transport_queue","transport","exited"]: return false
		if batch.get("route", "") not in ["","taxi","metro","minibus","bus"]: return false
		if batch.stage in ["transport","exited"] and batch.route == "": return false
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
		if f.state in ["landing", "taxi_in", "taxi_out", "takeoff"]:
			var r = int(f.get("runway",0))
			if r < 0 or r >= int(data.get("runways",1)) or runway_owners.has(r): return false
			runway_owners[r] = int(f.id)
			moving.append(int(f.id))
		if f.state not in ["holding", "departed", "diverted"]:
			if int(f.gate) < 0 or int(f.gate) >= int(data.gates) or int(f.gate) in occupied: return false
			occupied.append(int(f.gate))
	var batch_ids=[]
	var passenger_totals={}
	for batch in data.get("passenger_batches",[]):
		if int(batch.flight) not in seen: return false
		var batch_key=str(int(batch.flight))+":"+str(int(batch.index))
		if batch_key in batch_ids: return false
		batch_ids.append(batch_key)
		passenger_totals[int(batch.flight)]=int(passenger_totals.get(int(batch.flight),0))+int(batch.count)
		if batch.stage in ["curb","transport_queue","transport","exited"] and batch.route=="": return false
	for f in data.flights:
		if int(passenger_totals.get(int(f.id),0))>int(f.pax): return false
	if data.has("transit") and not Transit.valid(data.transit,data.get("passenger_batches",[])): return false
	if int(data.runway_id) != int(runway_owners.get(0,-1)): return false
	if int(data.get("runway2_id",-1)) != int(runway_owners.get(1,-1)): return false
	cash = int(data.cash); reputation = clampf(float(data.reputation), 0, 100); day = int(data.day)
	elapsed = float(data.elapsed); spawned = int(data.spawned); completed = int(data.completed)
	diverted = int(data.diverted); earned = int(data.earned); served = int(data.served)
	total_completed = int(data.total_completed); total_passengers = int(data.total_passengers)
	gates = int(data.gates); fleet = int(data.fleet); terminal = int(data.terminal); runway_level = int(data.runway_level)
	flights = data.flights.duplicate(true); next_spawn = float(data.next_spawn); runway_id = int(data.runway_id)
	selected_id = int(data.selected_id); selected_gate = int(data.selected_gate); shift_over = bool(data.get("shift_over", false))
	contracts_claimed = data.contracts_claimed.duplicate(); ledger = data.ledger.duplicate(true)
	auto_ops = bool(data.get("auto_ops", true)); runways = int(data.get("runways",1)); runway2_id = int(data.get("runway2_id",-1))
	aircraft_engine = int(data.get("aircraft_engine",1)); aircraft_cabin = int(data.get("aircraft_cabin",1))
	passport_level = int(data.get("passport_level",1)); baggage_level = int(data.get("baggage_level",1)); transport_level = int(data.get("transport_level",1))
	passenger_batches = data.get("passenger_batches",[]).duplicate(true)
	passengers_exited = int(data.get("passengers_exited",0))
	transport_counts = data.get("transport_counts",{"taxi":0,"metro":0,"minibus":0}).duplicate()
	for route in Transit.ROUTES:
		if not transport_counts.has(route): transport_counts[route]=0
	transit=Transit.new()
	if data.has("transit"):
		transit.vehicles=data.transit.vehicles.duplicate(true); transit.ticket=int(data.transit.ticket)
	else:
		for batch in passenger_batches:
			batch["remaining"]=int(batch.count) if batch.stage!="exited" else 0
			batch["arrived"]=int(batch.count) if batch.stage=="exited" else 0
			batch["in_transit"]=0; batch["ticket"]=0
			if batch.stage in ["transport","transport_queue"]: transit.enqueue(batch)
	var legacy_cities=["DUBAI","ISTANBUL","DOHA","MUSCAT","ATHENS","BAKU","TEHRAN","ROME","VIENNA","TASHKENT"]
	for f in flights:
		var index=legacy_cities.find(str(f.city))
		if index>=0: f.city=CITIES[index]
		if not data.has("passenger_batches") and f.state in ["gate","ready"]: create_passengers(f)
	for entry in ledger:
		var reason=str(entry.get("reason",""))
		if reason.contains("upgrade"): entry.reason="ارتقای فرودگاه ـ نسخهٔ قبل"
		elif reason.contains("turnaround"): entry.reason="درآمد پرواز ـ نسخهٔ قبل"
		elif reason.contains("bonus"): entry.reason="پاداش شیفت ـ نسخهٔ قبل"
		elif reason.contains("costs"): entry.reason="هزینهٔ روزانه ـ نسخهٔ قبل"
		elif reason.contains("contract"): entry.reason="پاداش مأموریت ـ نسخهٔ قبل"
		elif reason.contains("penalty"): entry.reason="جریمهٔ تغییر مقصد ـ نسخهٔ قبل"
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
