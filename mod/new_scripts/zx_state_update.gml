/// zx_state_update()
// ZX: after a load state, puts Link on the remembered spot once the scene has started.
// Called every frame from zx_hotkeys_update().

if(!g.zx_state_pending) exit;

if (++g.zx_state_wait > 600)
{   // the scene never came up. Give up quietly.
    g.zx_state_pending = false;
    exit;
}

if(!instance_exists(global.pc) 
||  g.room_type!="A" 
||  g.exit_leave 
||  g.rm_name!=g.zx_state_rm 
|| !is_real(g.zx_state_x) 
|| !is_real(g.zx_state_y) )
{
    exit;
}

// Hold him there until the walk-in at the scene's entrance is over.
set_xy(global.pc, g.zx_state_x, g.zx_state_y);
with(global.pc){hspd = 0; vspd = 0;}
if(!g.EnterRoom_control_timer) g.zx_state_pending = false;
