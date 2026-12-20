extends SceneTree
const Walk=preload("res://scripts/walk_math.gd")
var failures: int=0
var assertions: int=0
func check(value: bool, message: String) -> void:
	assertions+=1
	if not value: failures+=1; printerr("TEST FAILED: ",message)
func _initialize() -> void:
	var nav=Walk.new()
	nav.add_obstacle(Rect2(1,-5,1,10))
	check(not nav.blocked(Vector2.ZERO),"Free point is walkable")
	check(nav.blocked(Vector2(1.2,0)),"Circle cannot enter wall")
	check(nav.blocked(Vector2(.7,0)),"Player radius is respected")
	var moved=nav.move_circle(Vector2.ZERO,Vector2(4,0))
	check(moved.x<=1-Walk.RADIUS and moved.x>0,"Substeps stop fast movement before thin wall")
	var slide=nav.move_circle(Vector2.ZERO,Vector2(4,3))
	check(slide.x<=1-Walk.RADIUS and slide.y>1,"Blocked movement slides along wall")
	check(not nav.blocked(slide),"Sliding ends outside geometry")
	check(nav.blocked(Vector2(200,0)),"Coastal boundary prevents walking into ocean")
	var straight=Walk.movement(Vector2(0,-1),0,.1)
	var diagonal=Walk.movement(Vector2(1,-1),0,.1)
	check(is_equal_approx(straight.length(),diagonal.length()),"Diagonal speed is normalized")
	check(Walk.movement(Vector2(99,99),0,5).length()<=.701,"Input and large frame delta bounded")
	check(Walk.movement(Vector2(0,-1),PI*.5,.1).x<-.69,"Movement rotates with camera heading")
	check(is_equal_approx(Walk.floor_height(Vector2(0,-42)),.5),"Terminal floor matches rendered mesh")
	check(Walk.floor_height(Vector2(57,-93))>6,"Metro ramp reaches elevated deck")
	check(Walk.detail_tier(Vector3.ZERO,Vector3(10,2,0),true)==2,"Nearby passengers keep limbs")
	check(Walk.detail_tier(Vector3.ZERO,Vector3(40,2,0),true)==1,"Medium passengers use body-only LOD")
	check(Walk.detail_tier(Vector3.ZERO,Vector3(90,2,0),true)==0,"Distant passengers skip transform writes")
	check(Walk.detail_tier(Vector3.ZERO,Vector3(90,2,0),false)==2,"Overview retains complete scene")
	# Reproducible work-count comparison, NOT a wall-clock FPS claim.
	var grid=Walk.new()
	for x in range(60):
		for z in range(60): grid.add_obstacle(Rect2(-110+x*4,-95+z*4,1,1))
	grid.move_circle(Vector2(1.5,1.5),Vector2(.2,0))
	check(grid.last_candidates<40,"Grid broad phase avoids testing all 3600 obstacles")
	var reference=0; var optimized=0
	for i in range(120):
		var at=Vector3(i-60,0,i-60)
		reference+=30
		var tier=Walk.detail_tier(at,Vector3.ZERO,true)
		optimized+=30 if tier==2 else (6 if tier==1 else 0)
	check(optimized<reference,"Distance tiers reduce instance writes for fixed scene")
	print("SKYPORT_MATH_WORK: obstacles=3600 maximum_local_candidates=",grid.last_candidates," reference_instance_writes=",reference," lod_instance_writes=",optimized)
	print("SKYPORT_WALK_TESTS: ",assertions," assertions; ",failures," failures")
	quit(1 if failures else 0)
