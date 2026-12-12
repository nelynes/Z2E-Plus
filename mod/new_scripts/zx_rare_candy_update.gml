/// zx_rare_candy_update()
// ZX: the dev room NPC (NPC_D version 3). Called from NPC_D_update().
// "WANT A RARE CANDY?"  YES: the same reward as placing a crystal in a palace 
// statue: magic and life refill, then enough XP to reach the next level. 
// No crystal is involved, so none is used up.

switch(sub_state)
{
    case SUB_STATE_IDLE1:{
    if (is_talking 
    &&  g.dialogue_source==id )
    {
        dialogue_ver = "A";
        g.gui_state  = g.gui_state_DIALOGUE3; // adds the YES / NO choice
        sub_state    = SUB_STATE_OFFER;
    }
    break;}
    
    case SUB_STATE_OFFER:{
    if (g.gui_state!=g.gui_state_NONE) break;
    // A choice has been made.
    
    if (g.DIALOGUE_WINDOW.cursor_option==Input.L)
    {   // "YES"
        g.StatRestore_timer_mp = get_stat_max(STR_Magic);
        g.StatRestore_timer_hp = get_stat_max(STR_Heart);
        if (f.xpNext>f.xp) f.xpPending = max(f.xpPending, f.xpNext-f.xp);
        aud_play_sound(get_audio_theme_track(STR_Sword+STR_Beam));
    }
    
    g.pc_lock = 0;
    sub_state = SUB_STATE_IDLE1;
    break;}
}
