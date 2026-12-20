extends SceneTree
const Flow=preload("res://scripts/transit_flow.gd")
const Sim=preload("res://scripts/simulation.gd")
var assertions=0
var failures=0
func expect(value: bool, reason: String) -> void:
	assertions+=1
	if not value:
		failures+=1; printerr("TEST FAILED: ",reason)
func batch(index: int, count: int, route: String) -> Dictionary:
	return {"flight":101,"gate":0,"index":index,"count":count,"route":route,"stage":"curb","time":0.0,"duration":1.0,"remaining":count,"arrived":0,"in_transit":0,"ticket":0}
func _initialize() -> void:
	call_deferred("run_tests")
func run_tests() -> void:
	var flow=Flow.new(); var first=batch(0,7,"taxi"); var second=batch(1,2,"taxi")
	flow.enqueue(first); flow.enqueue(second)
	var people=[second,first] # Deliberately shuffle backing array; ticket order is authoritative.
	expect(flow.queue("taxi",people)[0]==first,"FIFO independent of backing-array order")
	expect(flow.waiting("taxi",people)==9,"Exact initial taxi queue count")
	flow.tick(3,people,false)
	expect(first.remaining==3 and first.in_transit==4 and second.remaining==2,"Taxi boards four, splitting oldest group before newer ticket")
	expect(flow.vehicles.taxi.manifest.size()==1,"Only oldest batch gets first taxi")
	expect(Flow.valid(flow.serialize(),people),"Partial boarding snapshot is valid")
	expect(flow.tick(4,people,false).is_empty(),"Boarding is not yet a city arrival")
	var arrivals=flow.tick(5,people,false)
	expect(arrivals.size()==1 and arrivals[0].amount==4 and first.arrived==4,"Arrival counts exactly once after vehicle journey")
	flow.tick(3,people,false)
	expect(first.remaining==0 and second.remaining==1 and second.in_transit==1,"Next taxi serves remainder before second ticket")
	expect(Flow.valid(flow.serialize(),people),"Mixed-batch manifest remains conserved")
	flow.tick(24,people,false)
	expect(first.arrived==7 and second.arrived==2,"All passengers eventually arrive with large-delta transitions")
	expect(flow.waiting("taxi",people)==0 and Flow.valid(flow.serialize(),people),"Exited state conserved")
	expect(flow.tick(50,people,false).is_empty(),"No repeated exit counting")
	for route in Flow.ROUTES:
		var f=Flow.new(); var b=batch(0,int(Flow.SEATS[route])+3,route); f.enqueue(b)
		f.tick(float(Flow.TIMES[route][0]),[b],true)
		expect(int(b.in_transit)==int(Flow.SEATS[route]) and b.remaining==3,"Exact seat capacity: "+route)
		expect(Flow.valid(f.serialize(),[b]),"Valid full capacity: "+route)
		var over=f.serialize(); over.vehicles[route].manifest[0].amount+=1
		expect(not Flow.valid(over,[b]),"Overcapacity or mismatched manifest rejected: "+route)
	var locked=Flow.new(); var mb=batch(0,5,"metro"); locked.enqueue(mb); locked.tick(40,[mb],false)
	expect(mb.remaining==5 and mb.in_transit==0,"Locked metro never boards")
	locked.tick(8,[mb],true); expect(mb.in_transit==5,"Unlocked metro boards")
	# Split and unsplit time agree across all vehicle phases, not just one transition per call.
	var f1=Flow.new(); var f2=Flow.new(); var b1=batch(0,19,"taxi"); var b2=b1.duplicate(true)
	f1.enqueue(b1); f2.enqueue(b2); f1.tick(48,[b1],true)
	for i in range(480): f2.tick(.1,[b2],true)
	expect(b1==b2,"Conservation is independent of frame partition")
	expect(f1.vehicles.taxi.phase==f2.vehicles.taxi.phase,"Vehicle phase is frame-partition independent")
	# Save/restore must preserve partial queues and live manifests, atomically.
	var sim=Sim.new(8); var id=sim.spawn_flight(); sim.flight(id).state="gate"; sim.flight(id).gate=0
	sim.create_passengers(sim.flight(id))
	for b in sim.passenger_batches:
		b.route="taxi"; sim.transit.enqueue(b)
	sim.transit.tick(3,sim.passenger_batches,false)
	var saved=sim.serialize(); var copy=Sim.new(12)
	expect(copy.restore(saved),"New-format partial queue saves restore")
	expect(copy.transit.serialize()==sim.transit.serialize(),"Live manifest and vehicle timer round-trip")
	expect(copy.passenger_batches==sim.passenger_batches,"Tickets and remaining counts round-trip")
	var before=copy.serialize(); var bad=saved.duplicate(true); bad.transit.vehicles.taxi.manifest[0].amount=900
	expect(not copy.restore(bad) and copy.serialize()==before,"Overcapacity save rejected atomically")
	bad=saved.duplicate(true); bad.passenger_batches[0].remaining+=1
	expect(not copy.restore(bad),"Broken conservation rejected")
	bad=saved.duplicate(true); bad.passenger_batches[1].ticket=bad.passenger_batches[0].ticket
	expect(not copy.restore(bad),"Duplicate FIFO tickets rejected")
	bad=saved.duplicate(true); bad.transit.vehicles.taxi.time=NAN
	expect(not copy.restore(bad),"Nonfinite vehicle time rejected")
	bad=saved.duplicate(true); bad.passenger_batches[0].remaining=.5
	expect(not copy.restore(bad),"Fractional people rejected")
	# 2.1 timed transport saves become an ordered queue without losing or double-counting anyone.
	var old=saved.duplicate(true); old.erase("transit"); old.transport_counts.erase("bus")
	for b in old.passenger_batches:
		b.stage="transport"
		for field in ["remaining","arrived","in_transit","ticket"]: b.erase(field)
	expect(copy.restore(old),"2.1 live transport save migrates")
	expect(copy.transit.waiting("taxi",copy.passenger_batches)==sim.flight(id).pax,"Migration retains every undelivered passenger")
	expect(Flow.valid(copy.transit.serialize(),copy.passenger_batches) and copy.transport_counts.bus==0,"Migrated save valid and bus counter initialized")
	print("SKYPORT_TRANSIT_TESTS: ",assertions," assertions, ",failures," failures")
	await process_frame
	quit(0 if failures==0 else 1)
