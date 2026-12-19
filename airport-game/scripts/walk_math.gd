class_name AirportWalkMath
extends RefCounted
## Analytic XZ visitor controller. No rigid bodies, triangle meshes or physics queries.
## Uniform-grid broad phase + circle/AABB narrow phase; substeps prevent wall tunneling.
const CELL: float = 8.0
const RADIUS: float = .48
const STEP: float = .22
const BOUNDS = Rect2(-117,-102,234,191)
var obstacles: Array[Rect2] = []
var grid: Dictionary = {}
var last_candidates: int = 0
var last_checks: int = 0

func add_obstacle(rect: Rect2) -> void:
	var index=obstacles.size(); obstacles.append(rect)
	var low=Vector2i(floori(rect.position.x/CELL),floori(rect.position.y/CELL))
	var high=Vector2i(floori(rect.end.x/CELL),floori(rect.end.y/CELL))
	for x in range(low.x,high.x+1):
		for y in range(low.y,high.y+1):
			var key=Vector2i(x,y)
			if not grid.has(key): grid[key]=[]
			grid[key].append(index)

func nearby(point: Vector2) -> Array:
	var ids={}
	var low=Vector2i(floori((point.x-RADIUS)/CELL),floori((point.y-RADIUS)/CELL))
	var high=Vector2i(floori((point.x+RADIUS)/CELL),floori((point.y+RADIUS)/CELL))
	for x in range(low.x,high.x+1):
		for y in range(low.y,high.y+1):
			for index in grid.get(Vector2i(x,y),[]): ids[index]=true
	return ids.keys()

func blocked(point: Vector2) -> bool:
	if not BOUNDS.grow(-RADIUS).has_point(point): return true
	var candidates=nearby(point); last_candidates=maxi(last_candidates,candidates.size())
	for index in candidates:
		last_checks+=1
		var rect=obstacles[index]
		var closest=Vector2(clampf(point.x,rect.position.x,rect.end.x),clampf(point.y,rect.position.y,rect.end.y))
		if point.distance_squared_to(closest)<RADIUS*RADIUS: return true
	return false

func move_circle(from: Vector2, displacement: Vector2) -> Vector2:
	last_candidates=0; last_checks=0
	# Limit caller input and time as well; this method never performs unbounded work.
	var motion=displacement.limit_length(4.0)
	var steps=maxi(1,ceili(motion.length()/STEP)); var step=motion/steps
	var result=from
	for i in range(steps):
		var candidate=result+Vector2(step.x,0)
		if not blocked(candidate): result=candidate
		candidate=result+Vector2(0,step.y)
		if not blocked(candidate): result=candidate
	return result

static func movement(stick: Vector2, angle: float, seconds: float) -> Vector2:
	# Unit-disc input means diagonal motion never exceeds straight-line speed.
	return stick.limit_length(1).rotated(-angle)*minf(maxf(seconds,0),.1)*7.0

static func floor_height(point: Vector2, metro_enabled: bool=true) -> float:
	# Closed-form elevated metro walkway, apron, terminal and terrain surfaces.
	if metro_enabled and absf(point.x-57)<2.4 and point.y>=-94 and point.y<=-72:
		return lerpf(.5,6.6,clampf((-point.y-72)/20,0,1))
	if metro_enabled and absf(point.y+95)<2.5: return 6.6
	if Rect2(-97,-73,194,57).has_point(point): return .5
	if Rect2(-103,-24,206,52).has_point(point): return .4
	return .25

static func detail_tier(point: Vector3, viewer: Vector3, walking: bool) -> int:
	if not walking: return 2
	var distance_squared=Vector2(point.x-viewer.x,point.z-viewer.z).length_squared()
	if distance_squared>4900: return 0
	return 2 if distance_squared<484 else 1
