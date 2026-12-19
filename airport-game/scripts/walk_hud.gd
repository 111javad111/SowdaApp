extends Control
## Lightweight overlay, drawn in 2D above the actual perspective camera.
var world: Control
var heading: Label
var info: Label
var exit_button: Button
var next_button: Button
const FONT=preload("res://assets/Vazirmatn-Regular.ttf")

func _ready() -> void:
	mouse_filter=Control.MOUSE_FILTER_IGNORE
	layout_direction=Control.LAYOUT_DIRECTION_RTL
	var bar=HBoxContainer.new(); bar.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	bar.offset_left=16; bar.offset_right=-16; bar.offset_top=12; add_child(bar)
	heading=Label.new(); heading.text="سالن ورود | اول‌شخص"; heading.add_theme_font_override("font",FONT)
	heading.add_theme_font_size_override("font_size",22); heading.size_flags_horizontal=Control.SIZE_EXPAND_FILL; bar.add_child(heading)
	next_button=make_button("محل بعدی",func(): world.next_walk_zone()); bar.add_child(next_button)
	exit_button=make_button("نمای مدیریتی",func(): world.exit_walk()); bar.add_child(exit_button)
	var backing=ColorRect.new(); backing.color=Color(.035,.10,.15,.88); backing.mouse_filter=Control.MOUSE_FILTER_IGNORE
	backing.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_RIGHT)
	backing.offset_left=-880; backing.offset_right=-10; backing.offset_top=-56; backing.offset_bottom=-8; add_child(backing)
	info=Label.new(); info.text="حرکت: دایرهٔ چپ یا WASD  |  نگاه: کشیدن سمت راست  |  خروج: بازگشت"
	info.add_theme_font_override("font",FONT); info.add_theme_font_size_override("font_size",16)
	info.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_RIGHT)
	info.offset_left=-850; info.offset_right=-20; info.offset_top=-46; info.offset_bottom=-15
	add_child(info)

func make_button(text: String, callback: Callable) -> Button:
	var b=Button.new(); b.text=text; b.custom_minimum_size=Vector2(150,52)
	b.pressed.connect(func(): callback.call_deferred()); return b

func _draw() -> void:
	var center=Vector2(108,size.y-108)
	draw_circle(center,78,Color(.035,.12,.18,.66))
	draw_arc(center,78,0,TAU,64,Color("67e1c2"),2,true)
	draw_circle(center+world.move_stick*53,25,Color(.4,.88,.76,.85))
	var cross=size*.5
	draw_line(cross-Vector2(7,0),cross+Vector2(7,0),Color(.9,1,1,.7),1)
	draw_line(cross-Vector2(0,7),cross+Vector2(0,7),Color(.9,1,1,.7),1)

func _process(_delta: float) -> void:
	queue_redraw()
