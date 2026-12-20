extends SceneTree
var failures: int = 0
var assertions: int = 0
const Sim = preload("res://scripts/simulation.gd")

func expect(value: bool, message: String) -> void:
	assertions += 1
	if not value:
		failures += 1
		printerr("TEST FAILED: ",message)

func advance(sim: AirportSimulation, seconds: float) -> void:
	for i in range(int(seconds*10)): sim.tick(.1)

func _initialize() -> void:
	call_deferred("run_tests")

func run_tests() -> void:
	var s = Sim.new(42)
	var first = s.spawn_flight()
	var second = s.spawn_flight()
	expect(s.active_flights().size()==2,"Two arrivals created")
	expect(s.clear_to_land(first,0),"First landing clears")
	expect(not s.clear_to_land(second,1),"Runway interlock rejects second landing")
	expect(s.runway_id==first,"Runway owner preserved")
	expect(not s.start_service(first,"fuel"),"Cannot service airborne plane")
	advance(s,24)
	expect(s.flight(first).state=="gate","Arrival reaches assigned gate")
	expect(s.runway_id==-1,"Runway released only after taxi-in")
	expect(not s.clear_to_land(second,0),"Occupied stand rejected")
	expect(s.clear_to_land(second,1),"Second arrival uses free stand")
	expect(not s.clear_departure(first),"Unserviced aircraft cannot depart")
	expect(s.start_service(first,"fuel"),"Fuel crew dispatch")
	expect(not s.start_service(first,"fuel"),"Duplicate crew dispatch rejected")
	expect(s.start_service(first,"bags"),"Baggage crew dispatch")
	expect(s.start_service(first,"catering"),"Catering crew dispatch")
	advance(s,24)
	expect(s.flight(first).state=="ready","All services required for ready state")
	expect(not s.start_service(second,"fuel") if s.service_busy("fuel")>=s.fleet else true,"Crew capacity respected")
	var cash_before = s.cash
	expect(s.clear_departure(first),"Ready aircraft departs with free runway")
	expect(not s.clear_departure(first),"Duplicate departure rejected")
	advance(s,24)
	expect(s.flight(first).state=="departed","Flight finishes takeoff")
	expect(s.cash>cash_before,"Revenue received after takeoff")
	expect(s.gate_owner(0)==-1,"Stand released")
	expect(s.completed==1,"Completion counted once")
	var after = s.cash
	advance(s,2)
	expect(s.cash==after,"No duplicate reward")
	# Simultaneous service capacity and fleet upgrades.
	var a = Sim.new(55)
	a.cash=10000
	var x=a.spawn_flight(); var y=a.spawn_flight()
	for pair in [[x,0],[y,1]]:
		a.flight(pair[0]).state="gate"; a.flight(pair[0]).gate=pair[1]
	expect(a.start_service(x,"fuel"),"First fuel service starts")
	expect(not a.start_service(y,"fuel"),"One fuel crew cannot serve two planes")
	expect(a.buy_upgrade("fleet"),"Fleet upgrade succeeds")
	expect(a.start_service(y,"fuel"),"Extra crew enables concurrent service")
	# Funds, level cap and failed purchase cannot change balance.
	var u=Sim.new(3); u.cash=0
	expect(not u.buy_upgrade("gate") and u.gates==3 and u.cash==0,"Unaffordable upgrade is atomic")
	u.cash=100000
	for i in range(3): expect(u.buy_upgrade("gate"),"Gate expansion succeeds")
	var old_cash=u.cash
	expect(not u.buy_upgrade("gate") and u.cash==old_cash and u.gates==6,"Gate cap enforced without deduction")
	# Exactly-once contract payout.
	u.completed=3
	var before=u.cash
	expect(u.claim_contract(0),"Completed contract can be claimed")
	expect(not u.claim_contract(0),"Contract cannot pay twice")
	expect(u.cash==before+250,"Correct contract reward")
	# Persistence includes live movement and service timers.
	var data=a.serialize()
	var loaded=Sim.new(4)
	expect(loaded.restore(data),"State restores")
	expect(loaded.flights.size()==2 and loaded.fleet==2,"Fleet and aircraft persist")
	expect(loaded.flight(x).services.fuel==a.flight(x).services.fuel,"Service countdown persists")
	expect(loaded.save_game(),"Atomic save succeeds")
	var disk=Sim.new(5)
	expect(disk.load_game() and disk.cash==loaded.cash,"Save reload matches")
	# Reject corrupt or inconsistent state before applying it.
	var bad=data.duplicate(true); bad.gates=100
	var unchanged=loaded.cash
	expect(not loaded.restore(bad) and loaded.cash==unchanged,"Invalid schema is rejected without mutation")
	bad=data.duplicate(true); bad.flights[1].gate=0
	expect(not loaded.restore(bad),"Duplicate gate occupancy is rejected")
	bad=data.duplicate(true); bad.version=999
	expect(not loaded.restore(bad),"Unknown save version rejected")
	# Holding timeout and day progression.
	var d=Sim.new(9); d.spawn_flight(); d.flight(101).patience=1
	advance(d,2)
	expect(d.flight(101).state=="diverted" and d.diverted==1,"Unanswered flight diverts")
	expect(not d.next_day(),"Cannot skip an active shift")
	# Play a full shift with an actual controller, checking safety invariants on every tick.
	var full=Sim.new(15)
	for tick in range(16000):
		for f in full.active_flights():
			if f.state=="holding" and full.runway_id==-1 and full.first_free_gate()!=-1:
				full.clear_to_land(int(f.id))
			elif f.state=="gate": full.service_all(int(f.id))
			elif f.state=="ready" and full.runway_id==-1: full.clear_departure(int(f.id))
		full.tick(.1)
		var occupied=[]; var movements=0
		for f in full.active_flights():
			if f.state in ["landing","taxi_in","taxi_out","takeoff"]: movements+=1
			if int(f.gate)>=0:
				if int(f.gate) in occupied: expect(false,"Never overlap stand reservations")
				occupied.append(int(f.gate))
		if movements>1: expect(false,"Never overlap runway movements")
		if full.shift_over: break
	expect(full.shift_over,"Shift ends without deadlock")
	expect(full.completed==full.target_flights(),"Competent play can complete all flights")
	expect(full.diverted==0,"Balanced first shift permits zero diversions")
	expect(full.next_day() and full.day==2,"Next day advances and resets")
	expect(full.flights.is_empty() and full.completed==0,"Per-shift state resets")
	expect(full.total_completed==8,"Lifetime progress retained")
	# 2.0: independent runways, mechanical aircraft/building upgrades, passenger lifecycle.
	var city=Sim.new(2026); city.cash=100000; city.day=2
	expect(city.buy_upgrade("second_runway") and city.runways==2,"Second runway unlocks")
	var f1=city.spawn_flight(); var f2=city.spawn_flight(); var f3=city.spawn_flight()
	expect(city.clear_to_land(f1,0) and city.clear_to_land(f2,1),"Independent runways accept two aircraft")
	expect(not city.clear_to_land(f3,2),"Both occupied runways reject a third movement")
	expect(city.flight(f1).runway!=city.flight(f2).runway,"Flights reserve distinct runways")
	var snapshot=city.serialize(); var copy=Sim.new(1)
	expect(copy.restore(snapshot) and copy.runway2_id==city.runway2_id,"Two-runway movement restores")
	var corrupted=snapshot.duplicate(true); corrupted.flights[1].runway=0
	expect(not copy.restore(corrupted),"Conflicting second-runway save rejected")
	var locked=Sim.new(1); locked.cash=10000
	expect(not locked.buy_upgrade("second_runway") and locked.runways==1,"Second runway progression lock")
	for kind in ["engine","cabin","passport","baggage","transport"]:
		expect(city.buy_upgrade(kind),"New upgrade applies: "+kind)
	expect(city.aircraft_engine==2 and city.aircraft_cabin==2,"Aircraft development persists in model")
	var data2=city.serialize(); expect(copy.restore(data2),"New upgrades round-trip")
	expect(copy.passport_level==2 and copy.baggage_level==2 and copy.transport_level==2,"Building upgrades round-trip")
	# Unloaded luggage is required; passport queues have a bounded active capacity.
	var p=Sim.new(8); var pid=p.spawn_flight(); var pf=p.flight(pid)
	pf.state="gate"; pf.gate=0; p.create_passengers(pf)
	var expected_pax=int(pf.pax)
	advance(p,40)
	expect(p.passenger_count("baggage_wait")==expected_pax,"No passenger collects luggage before unload")
	expect(p.passengers_exited==0,"No passenger skips baggage stage")
	var saved=p.serialize(); expect(copy.restore(saved),"Passenger queues and positions restore")
	var duplicate_batch=saved.duplicate(true); duplicate_batch.passenger_batches.append(duplicate_batch.passenger_batches[0].duplicate(true))
	expect(not copy.restore(duplicate_batch),"Duplicate passenger groups rejected")
	var orphan_batch=saved.duplicate(true); orphan_batch.passenger_batches[0].flight=99999
	expect(not copy.restore(orphan_batch),"Passenger flight reference must exist")
	var legacy=saved.duplicate(true)
	for key in ["passenger_batches","transport_counts","auto_ops","runways","runway2_id","aircraft_engine","aircraft_cabin","passport_level","baggage_level","transport_level","passengers_exited"]: legacy.erase(key)
	legacy.flights[0].city="TEHRAN"
	expect(copy.restore(legacy) and copy.flight(pid).city=="تهران" and copy.auto_ops,"Version-one airport migrates to Persian automatic defaults")
	expect(copy.passenger_batches.size()==12,"Parked legacy flight receives passenger lifecycle on migration")
	var bad_batch=saved.duplicate(true); bad_batch.passenger_batches[0].duration=-1
	expect(not copy.restore(bad_batch),"Malformed passenger duration rejected atomically")
	p.cash=10000; p.buy_upgrade("transport"); p.service_all(pid)
	advance(p,240)
	expect(p.passengers_exited==expected_pax,"Exactly all passengers exit once")
	expect(p.transport_counts.taxi>0 and p.transport_counts.minibus>0 and p.transport_counts.metro>0,"All transport routes receive passengers")
	expect(p.transport_counts.taxi+p.transport_counts.minibus+p.transport_counts.bus+p.transport_counts.metro==expected_pax,"Transport counts conserve passenger total")
	var exited=p.passengers_exited; advance(p,10)
	expect(p.passengers_exited==exited,"Passenger transport cannot pay/count twice")
	# Automatic operations must complete an entire day without clicks or stalled passengers.
	var automatic=Sim.new(64); automatic.auto_ops=true
	for i in range(16000):
		automatic.tick(.1)
		if automatic.shift_over: break
	expect(automatic.shift_over and automatic.completed==8,"Automatic full day completes all flights")
	expect(automatic.passengers_exited==automatic.total_passengers,"All auto-day passengers reach the city")
	expect(automatic.passenger_batches.is_empty(),"Day closes only after terminal clears")
	var upgraded=Sim.new(40); var baseline=Sim.new(40)
	for model in [baseline,upgraded]:
		model.spawn_flight(); model.flight(101).state="gate"; model.flight(101).gate=0
	upgraded.cash=10000; upgraded.buy_upgrade("baggage")
	baseline.start_service(101,"bags"); upgraded.start_service(101,"bags")
	expect(upgraded.flight(101).services.bags<baseline.flight(101).services.bags,"Baggage upgrade genuinely speeds unloading")
	print("SKYPORT_TESTS: ",assertions," assertions; ",failures," failures")
	quit(1 if failures>0 else 0)
