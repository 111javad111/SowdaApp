class_name AirportVisualKit
extends RefCounted
## Original smooth, shared geometry and physically based materials (no voxel people).
static var meshes: Dictionary={}
static var surfaces: Dictionary={}
static var paints: Dictionary={}

static func rounded_box(detail: int=2) -> ArrayMesh:
	var key="bevel"+str(detail)
	if meshes.has(key): return meshes[key]
	var st=SurfaceTool.new(); st.begin(Mesh.PRIMITIVE_TRIANGLES)
	# Include the flat-face boundaries explicitly: uniform grids smear bevel
	# normals over the entire face and make long architectural panels look inflated.
	var coordinates=[-.5,-.4,.4,.5] if detail<=2 else [-.5,-.47,-.43,-.4,.4,.43,.47,.5]
	var cells=coordinates.size()-1
	var dirs=[Vector3.RIGHT,Vector3.LEFT,Vector3.UP,Vector3.DOWN,Vector3.FORWARD,Vector3.BACK]
	for normal in dirs:
		var u=Vector3.UP if absf(normal.y)<.5 else Vector3.RIGHT
		var v=normal.cross(u)
		for x in range(cells):
			for y in range(cells):
				for offset in [Vector2(0,0),Vector2(1,1),Vector2(1,0),Vector2(0,0),Vector2(0,1),Vector2(1,1)]:
					var uv=Vector2(float(coordinates[x+int(offset.x)])+.5,float(coordinates[y+int(offset.y)])+.5)
					var cube=normal*.5+u*(uv.x-.5)+v*(uv.y-.5)
					var inner=cube.clamp(Vector3.ONE*-.40,Vector3.ONE*.40)
					var smooth=(cube-inner).normalized()
					st.set_normal(smooth); st.set_uv(uv); st.add_vertex(inner+smooth*.1)
	var mesh=st.commit(); meshes[key]=mesh; return mesh

static func sphere_mesh() -> SphereMesh:
	if not meshes.has("sphere"):
		var m=SphereMesh.new(); m.radius=.5; m.height=1; m.radial_segments=24; m.rings=12; meshes["sphere"]=m
	return meshes.sphere

static func capsule_mesh() -> CapsuleMesh:
	if not meshes.has("capsule"):
		var m=CapsuleMesh.new(); m.radius=.5; m.height=2; m.radial_segments=16; m.rings=6; meshes["capsule"]=m
	return meshes.capsule

static func wheel_mesh() -> CylinderMesh:
	if not meshes.has("wheel"):
		var m=CylinderMesh.new(); m.top_radius=.5; m.bottom_radius=.5; m.height=1; m.radial_segments=24; meshes["wheel"]=m
	return meshes.wheel

static func pbr(color: Color, roughness: float=.55, metal: float=0) -> StandardMaterial3D:
	var key=color.to_html()+":"+str(roughness)+":"+str(metal)
	if paints.has(key): return paints[key]
	var m=StandardMaterial3D.new(); m.albedo_color=color; m.roughness=roughness; m.metallic=metal
	m.texture_filter=BaseMaterial3D.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS_ANISOTROPIC
	paints[key]=m; return m

static func surface(kind: String) -> StandardMaterial3D:
	if surfaces.has(kind): return surfaces[kind]
	var m=pbr(Color.WHITE,.72).duplicate()
	m.albedo_texture=load("res://assets/surfaces/"+kind+".png")
	m.normal_enabled=true; m.normal_texture=load("res://assets/surfaces/"+kind+"_normal.png"); m.normal_scale=.35
	# These floors/counters are axis-aligned: ordinary tiled UVs need one
	# albedo + one normal fetch, rather than three projections of each.
	m.uv1_scale=Vector3(42,13,1) if kind=="stone" else (Vector3(55,4,1) if kind=="asphalt" else Vector3(2,1,1))
	if kind=="stone": m.roughness=.28; m.metallic=.07
	surfaces[kind]=m; return m

static func instance(parent: Node3D, mesh: Mesh, at: Vector3, extent: Vector3, mat: Material) -> MeshInstance3D:
	var node=MeshInstance3D.new(); node.mesh=mesh; node.material_override=mat
	parent.add_child(node); node.position=at; node.scale=extent; node.set_meta("kit_static",true)
	if at.y<.9 and maxf(extent.x,extent.z)>30: node.cast_shadow=GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return node

static func segment(parent: Node3D, from: Vector3, to: Vector3, radius: float, mat: Material) -> MeshInstance3D:
	var direction=to-from
	var node=instance(parent,capsule_mesh(),(from+to)*.5,Vector3(radius,direction.length()*.5,radius),mat)
	if direction.normalized().dot(Vector3.UP)<.999:
		var z=direction.normalized().cross(Vector3.RIGHT)
		if z.length_squared()<.01: z=direction.normalized().cross(Vector3.FORWARD)
		node.basis=Basis(z.normalized().cross(direction.normalized()).normalized(),direction.normalized(),z.normalized()).scaled(node.scale)
	return node

static func extruded_polygon(parent: Node3D, points: PackedVector2Array, depth: float, mat: Material) -> MeshInstance3D:
	# Polygon lives in XZ. Flat surfaces receive proper normals for sunlight/shadows.
	var triangles=Geometry2D.triangulate_polygon(points)
	var st=SurfaceTool.new(); st.begin(Mesh.PRIMITIVE_TRIANGLES)
	for side in [-1.0,1.0]:
		for i in range(0,triangles.size(),3):
			var order=[0,1,2] if side>0 else [2,1,0]
			for k in order:
				var p=points[triangles[i+k]]; st.set_normal(Vector3.UP*side); st.add_vertex(Vector3(p.x,side*depth*.5,p.y))
	for i in range(points.size()):
		var a=points[i]; var b=points[(i+1)%points.size()]
		var normal=Vector3(b.y-a.y,0,a.x-b.x).normalized()
		for p in [Vector3(a.x,-depth*.5,a.y),Vector3(b.x,-depth*.5,b.y),Vector3(b.x,depth*.5,b.y),Vector3(a.x,-depth*.5,a.y),Vector3(b.x,depth*.5,b.y),Vector3(a.x,depth*.5,a.y)]:
			st.set_normal(normal); st.add_vertex(p)
	var node=MeshInstance3D.new(); node.mesh=st.commit(); node.material_override=mat; parent.add_child(node); return node

static func vehicle(color: Color, coach: bool=false) -> Node3D:
	var n=Node3D.new(); var paint=pbr(color,.26,.32); var glass=pbr(Color("193c50"),.12,.46)
	var rubber=pbr(Color("19242e"),.9); var chrome=pbr(Color("b4c7cd"),.24,.85)
	var length=9.5 if coach else 4.6
	instance(n,rounded_box(4),Vector3(0,.85,0),Vector3(length,1.05,2.05),paint)
	instance(n,rounded_box(4),Vector3(-.25,1.65,0),Vector3(length*.74,1.12,1.86),glass)
	instance(n,rounded_box(4),Vector3(-.25,2.25,0),Vector3(length*.76,.16,1.92),paint)
	if coach:
		for i in range(7):
			for side in [-1,1]: instance(n,rounded_box(),Vector3(-3.25+i,1.75,side*.97),Vector3(.07,1,.08),chrome)
	for x in [-length*.32,length*.32]:
		for side in [-1,1]:
			var wheel=instance(n,wheel_mesh(),Vector3(x,.51,side*1.03),Vector3(.86,.27,.86),rubber); wheel.rotation.x=PI*.5
			var hub=instance(n,wheel_mesh(),Vector3(x,.51,side*1.18),Vector3(.46,.06,.46),chrome); hub.rotation.x=PI*.5
	for side in [-1,1]:
		instance(n,rounded_box(),Vector3(length*.49,1.02,side*.65),Vector3(.09,.25,.42),pbr(Color("fff7d4"),.18))
		instance(n,rounded_box(),Vector3(-length*.49,.94,side*.7),Vector3(.09,.18,.32),pbr(Color("c93e36"),.3))
		instance(n,rounded_box(),Vector3(0,.9,side*1.035),Vector3(length*.85,.08,.025),chrome)
	return n

static func batch_static(parent: Node3D) -> Dictionary:
	# Preserve 40 m culling granularity; collect only explicitly tagged, direct static children.
	var groups={}; var before=0
	for child in parent.get_children():
		if not child is MeshInstance3D or not child.has_meta("kit_static"): continue
		var extent=child.scale
		var tile=Vector2i(floori(child.position.x/40),floori(child.position.z/40)) if maxf(extent.x,extent.z)<40 else Vector2i(999,999)
		var key=str(child.mesh.get_instance_id())+":"+str(child.material_override.get_instance_id())+":"+str(tile)+":"+str(child.cast_shadow)
		if not groups.has(key): groups[key]={"mesh":child.mesh,"material":child.material_override,"shadow":child.cast_shadow,"transforms":[]}
		groups[key].transforms.append(child.transform); before+=1
		child.free()
	for key in groups:
		var group=groups[key]; var mm=MultiMesh.new(); mm.transform_format=MultiMesh.TRANSFORM_3D
		mm.mesh=group.mesh; mm.instance_count=group.transforms.size()
		for i in range(mm.instance_count): mm.set_instance_transform(i,group.transforms[i])
		var node=MultiMeshInstance3D.new(); node.multimesh=mm; node.material_override=group.material; node.cast_shadow=group.shadow; parent.add_child(node)
	return {"before":before,"after":groups.size()}
