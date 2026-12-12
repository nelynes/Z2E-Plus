/// zx_can_warp()
// ZX: true while Link is in a side view scene and nothing else is going on.

return instance_exists(g) 
    && instance_exists(f) 
    && instance_exists(global.pc) 
    && g.room_type=="A" 
    && g.gui_state==g.gui_state_NONE 
    && !g.exit_leave 
    && !g.pc_lock;
