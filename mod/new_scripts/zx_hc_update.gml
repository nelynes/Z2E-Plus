/// zx_hc_update()
// ZX: Hardcore mode. Called every frame from zx_hotkeys_update().
// Saves when a scene starts, and keeps track of lives, health and magic in
// between, so closing the app can not undo a bad moment.

if(!g.zx_hc) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

zx_hc_enforce();

if (g.room_type!="A"
|| !instance_exists(global.pc)
||  g.zx_hc_quitting )
{
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


if (g.zx_hc_pending)
{   // a scene has just started, see g_Room_Start()
    if (g.exit_leave) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

    g.zx_hc_pending = false;
    g.zx_hc_dying   = false;

    // Random battle scenes are not a place to come back to: the way out
    // of them depends on where Link stood on the overworld.
    // Nor is the dev room.
    if (is_string(f.reen)
    &&  g.rm_name!=Area_TownA+"76" 
    && !rm_get_encounter_types(g.rm_name) )
    {
        g.zx_hc_reen = f.reen;
    }

    zx_hc_save(true);
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


if (global.pc.state==global.pc.state_DEAD)
{   // The life is counted on the death screen, see zx_hc_death().
    // It is written down here already, in case the app is closed before that.
    if(!g.zx_hc_dying)
    {
        g.zx_hc_dying = true;
        zx_hc_write(2);
    }
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


g.zx_hc_t++;
if (g.zx_hc_t>=120) // at most every 2 seconds
{
    if (lives<g.zx_hc_lives
    || (g.zx_hc_hp>=0 && f.hp<g.zx_hc_hp)
    || (g.zx_hc_mp>=0 && f.mp<g.zx_hc_mp) )
    {
        zx_hc_write(1);
    }
}
