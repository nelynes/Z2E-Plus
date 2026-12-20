/// zx_bubbles()
// ZX: Redux rule, weaker Bubbles. A defeated Bubble normally returns when its
// room is entered again (respawn type 3). With the rule on it stays gone until
// the area is left, like most enemies (type 2). Giant Bubbles are left alone.
// Called when the enemy data is made and from zx_apply().

if(!instance_exists(g)) exit;

with(g)
{
    var _NAME = object_get_name(BubbA);
    if (is_undefined(dm_go_prop[?_NAME+"01"+STR_Respawn])) exit; // the enemy data is not made yet
    
    var _TYPE = 3;
    if (zx_val[18]) _TYPE = 2;
    
    dm_go_prop[?_NAME+"01"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"02"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"04"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"06"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"10"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"12"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"20"+STR_Respawn] = _TYPE;
    dm_go_prop[?_NAME+"22"+STR_Respawn] = _TYPE;
}
