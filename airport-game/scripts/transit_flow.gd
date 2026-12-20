class_name AirportTransitFlow
extends RefCounted
## FIFO seat allocation; exact counts stay independent of the bounded rendering pool.
const ROUTES=["taxi","minibus","bus","metro"]
const SEATS={"taxi":4,"minibus":16,"bus":40,"metro":80}
const TIMES={"taxi":[3.0,4.0,5.0],"minibus":[4.0,5.0,6.0],"bus":[6.0,6.0,8.0],"metro":[8.0,6.0,9.0]}
var vehicles: Dictionary={}
var ticket: int=0
func _init() -> void:
	for route in ROUTES: vehicles[route]={"phase":"approach","time":0.0,"manifest":[]}

static func key(batch: Dictionary) -> String:
	return str(int(batch.flight))+":"+str(int(batch.index))

func enqueue(batch: Dictionary) -> void:
	ticket+=1; batch["ticket"]=ticket
	batch["remaining"]=int(batch.get("remaining",batch.count))
	batch["arrived"]=int(batch.get("arrived",0)); batch["in_transit"]=int(batch.get("in_transit",0))
	batch.stage="transport_queue"; batch.time=0.0; batch.duration=1.0
	print("SKYPORT_QUEUE joined ",batch.route)

func queue(route: String, batches: Array) -> Array:
	var line=batches.filter(func(b): return str(b.get("route",""))==route and b.stage=="transport_queue" and int(b.get("remaining",b.count))>0)
	line.sort_custom(func(a,b): return int(a.get("ticket",0))<int(b.get("ticket",0)) if int(a.get("ticket",0))!=int(b.get("ticket",0)) else (int(a.flight)*100+int(a.index)<int(b.flight)*100+int(b.index)))
	return line

func waiting(route: String, batches: Array) -> int:
	var total=0
	for batch in queue(route,batches): total+=int(batch.get("remaining",batch.count))
	return total

func duration(route: String) -> float:
	return float(TIMES[route][["approach","boarding","travel"].find(str(vehicles[route].phase))])

func tick(delta: float, batches: Array, metro_open: bool) -> Array:
	var delivered=[]; var lookup={}
	if not is_finite(delta) or delta<=0: return delivered
	for batch in batches: lookup[key(batch)]=batch
	for route in ROUTES:
		if route=="metro" and not metro_open: continue
		var v=vehicles[route]; var budget=minf(delta,3600)
		while budget>0:
			var step=minf(budget,maxf(0,duration(route)-float(v.time)))
			v.time=float(v.time)+step; budget-=step
			if float(v.time)+.000001<duration(route): break
			v.time=0.0
			match str(v.phase):
				"approach":
					var line=queue(route,batches)
					if line.is_empty():
						v.time=duration(route); break
					v.phase="boarding"; var available=int(SEATS[route])
					for batch in line:
						if available==0: break
						var amount=mini(available,int(batch.remaining)); available-=amount
						batch.remaining=int(batch.remaining)-amount; batch.in_transit=int(batch.in_transit)+amount
						v.manifest.append({"flight":int(batch.flight),"index":int(batch.index),"amount":amount})
						if int(batch.remaining)==0: batch.stage="transport"
					print("SKYPORT_QUEUE boarding ",route," seats=",SEATS[route]-available)
				"boarding": v.phase="travel"
				"travel":
					for entry in v.manifest:
						var batch=lookup.get(key(entry),{})
						if batch.is_empty(): continue
						batch.in_transit=int(batch.in_transit)-int(entry.amount)
						batch.arrived=int(batch.arrived)+int(entry.amount)
						if int(batch.arrived)==int(batch.count): batch.stage="exited"
						delivered.append({"route":route,"amount":int(entry.amount)})
					v.manifest=[]; v.phase="approach"
	return delivered

func serialize() -> Dictionary:
	return {"ticket":ticket,"vehicles":vehicles.duplicate(true)}

static func integer(value) -> bool:
	return typeof(value) in [TYPE_INT,TYPE_FLOAT] and is_finite(float(value)) and float(value)>=0 and float(value)==floorf(float(value))

static func valid(data, batches: Array) -> bool:
	if not data is Dictionary or not data.get("vehicles") is Dictionary: return false
	if not integer(data.get("ticket")): return false
	var aboard={}; var lookup={}; var tickets=[]
	for batch in batches: lookup[key(batch)]=batch
	for route in ROUTES:
		var v=data.vehicles.get(route)
		if not v is Dictionary or v.get("phase","") not in ["approach","boarding","travel"]: return false
		var limit=float(TIMES[route][["approach","boarding","travel"].find(v.phase)])
		if typeof(v.get("time")) not in [TYPE_INT,TYPE_FLOAT] or not is_finite(float(v.time)) or float(v.time)<0 or float(v.time)>limit+.00001: return false
		if not v.get("manifest") is Array or v.manifest.size()>SEATS[route]: return false
		if (v.phase=="approach") != v.manifest.is_empty(): return false
		var total=0; var seen=[]
		for entry in v.manifest:
			if not entry is Dictionary: return false
			for field in ["flight","index","amount"]:
				if not integer(entry.get(field)): return false
			var id=key(entry)
			if not lookup.has(id) or id in seen or int(entry.amount)<1: return false
			if lookup[id].get("route","")!=route: return false
			seen.append(id); total+=int(entry.amount); aboard[id]=int(aboard.get(id,0))+int(entry.amount)
		if total>SEATS[route]: return false
	for batch in batches:
		for field in ["remaining","arrived","in_transit","ticket"]:
			if not integer(batch.get(field)): return false
		if int(batch.remaining)+int(batch.arrived)+int(batch.in_transit)!=int(batch.count): return false
		if int(batch.in_transit)!=int(aboard.get(key(batch),0)): return false
		if int(batch.ticket)>int(data.ticket): return false
		if int(batch.ticket)>0:
			if int(batch.ticket) in tickets: return false
			tickets.append(int(batch.ticket))
		if batch.stage=="transport_queue" and (int(batch.remaining)==0 or int(batch.ticket)==0): return false
		if batch.stage=="transport" and (int(batch.remaining)>0 or int(batch.in_transit)==0): return false
		if batch.stage=="exited" and int(batch.arrived)!=int(batch.count): return false
		if batch.stage not in ["transport_queue","transport","exited"] and (int(batch.remaining)!=int(batch.count) or int(batch.ticket)>0): return false
	return true
