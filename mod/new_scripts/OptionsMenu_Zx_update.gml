/// OptionsMenu_Zx_update()
// ZX: Gameplay & Accessibility page, and the Display page
// PRESETS (g.zx_val[12]): 0 Z2E stock locks the zx_in_preset() settings to Hoverbat's values, 1 custom,
// 2 Redux locks them too: Z2E stock with every Redux rule on. See zx_preset_value().


var _i, _idx, _count;

var _InputConfirm_pressed  = a_button_pressed || start_button_pressed;
var _InputConfirm_pressed2 = _InputConfirm_pressed || Input.pressedH;
var _COUNT0 = val(dm_options[?"Zx"+STR_Count]);


// -------------------------------------------------------------------------------
if(!timer)
{
    if (Backout_requested 
    ||  (Zx_row_idx[Zx_cursor]==-2 && _InputConfirm_pressed) )
    {
        aud_play_sound(BACK_SOUND1);
        timer = DURATION0;
        menu_state = menu_state_MAIN;
        exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
    }
}


// -------------------------------------------------------------------------------
if(!timer2)
{
    if (select_button_pressed 
    ||  Input.pressedV )
    {
        var _DIR = sign_(select_button_pressed || Input.Down_pressed);
        for(_i=0; _i<_COUNT0; _i++)
        {
            Zx_cursor += _DIR;
            Zx_cursor += _COUNT0;
            Zx_cursor  = Zx_cursor mod _COUNT0;
            _idx = Zx_row_idx[Zx_cursor];
            if (_idx!=-1 
            &&  Zx_row_page[Zx_cursor]==Zx_page 
            && !(g.zx_val[12]!=1 && zx_in_preset(_idx)) 
            && !(g.zx_hc && _idx>=0 && zx_hc_fixed(_idx)) ) break;//_i  // -1: section heading. Locked rows are skipped
        }
        aud_play_sound(CURSOR_SOUND1);
        timer2 = DURATION2;
        exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
    }
}


// -------------------------------------------------------------------------------
_idx = Zx_row_idx[Zx_cursor];
if(!timer 
&& (_idx==-3 || _idx==-4) 
&&  _InputConfirm_pressed )
{   // OTHER OPTIONS, DEV OPTIONS: the game's own pages
    if (_idx==-3)
    {
        Other_cursor = 0;
        Other_state  = Other_state_MAIN;
        menu_state   = menu_state_OTHER;
    }
    else
    {
        DevTools_cursor = DevTools.DEV_TOOLS_STATE;
        menu_state      = menu_state_DEV_TOOLS;
    }
    aud_play_sound(CONFIRM_SOUND1);
    timer = DURATION1;
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}

if (_idx>=0 
&&  _InputConfirm_pressed2 
&& !(g.zx_val[12]!=1 && zx_in_preset(_idx)) 
&& !(g.zx_hc && zx_hc_fixed(_idx)) ) // Hardcore mode: these can not be changed
{
    _count = val(dm_options[?"Zx"+hex_str(Zx_cursor)+STR_State+STR_Count], 1);
    var _DIR = -sign_(Input.Left_pressed);
    var _PRESET_PREV = g.zx_val[12];
    g.zx_val[_idx] += _DIR;
    g.zx_val[_idx] += _count;
    g.zx_val[_idx]  = g.zx_val[_idx] mod _count;
    if (g.zx_hc 
    &&  zx_hc_locked(_idx) )
    {   // Hardcore mode: nothing easier than the normal game. The easier choices are passed over.
        for(_i=0; _i<_count; _i++)
        {
            if (zx_hc_clamp(_idx, g.zx_val[_idx])==g.zx_val[_idx]) break;//_i
            g.zx_val[_idx] += _DIR;
            g.zx_val[_idx] += _count;
            g.zx_val[_idx]  = g.zx_val[_idx] mod _count;
        }
        g.zx_val[_idx] = zx_hc_clamp(_idx, g.zx_val[_idx]);
    }
    if (_idx==12 
    && !g.zx_hc )
    {   // PRESETS
        for(_i=0; _i<g.ZX_COUNT; _i++)
        {
            if(!zx_in_preset(_i)) continue;//_i
            if (_PRESET_PREV==1) g.zx_cust[_i] = g.zx_val[_i]; // leaving custom: the player's own values are kept
            if (g.zx_val[12]==1) g.zx_val[_i] = g.zx_cust[_i];   // custom: they come back
            else                 g.zx_val[_i] = zx_preset_value(g.zx_val[12], _i);
        }
    }
    zx_apply();
    if (_idx==9)
    {   // picture width: read at startup, before the preferences load
        ini_open("ZALiA_zx_state.ini");
        ini_write_real("display", "width", g.zx_val[9]);
        ini_close();
        if(!zx_set_width())
        {
            g.zx_note   = "WIDTH CHANGES AFTER THIS SCENE";
            g.zx_note_t = 120;
        }
    }
    save_game_pref();
    aud_play_sound(CURSOR_SOUND1);
    timer = DURATION0;
}
