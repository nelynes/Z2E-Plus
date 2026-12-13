# Adds the Difficulty & Accessibility page and its gameplay hooks to the ZALiA source.
import os, sys, shutil
SRC = sys.argv[1]            # ZALiA-main-source folder
ORIG = sys.argv[2]           # backup folder
S = os.path.join(SRC, 'scripts')

def rd(p): return open(p, 'rb').read().decode('latin-1')
def wr(p, t):
    b = t.replace('\r\n', '\n').replace('\n', '\r\n').encode('latin-1')
    if os.path.exists(p):
        with open(p, 'r+b') as f: f.write(b); f.truncate()
    else:
        open(p, 'wb').write(b)

DONE = set()
def patch(name, edits, root=S):
    assert name not in DONE, ('patched twice', name); DONE.add(name)
    p = os.path.join(root, name)
    bk = os.path.join(ORIG, name)
    if not os.path.exists(bk): shutil.copyfile(p, bk)
    t = rd(bk).replace('\r\n', '\n')
    for e in edits:
        old, new = e[0], e[1]
        if len(e) > 2:   # replace every occurrence
            assert t.count(old) >= 1, (name, old[:60])
            t = t.replace(old, new)
            continue
        if old is None:
            t = t.rstrip('\n') + '\n' + new
            continue
        n = t.count(old)
        assert n == 1, (name, n, old[:60])
        t = t.replace(old, new)
    wr(p, t)
    print('patched', name)

# ---------------------------------------------------------------- data / prefs
patch('init_mod_control_props.gml', [(
"mod_StabFrenzy             =  0; // 0: Off, 1: On\n",
"mod_StabFrenzy             =  0; // 0: Off, 1: On\n"
"\n"
"// ZX: Difficulty & Accessibility settings (see OptionsMenu_Create, page \"Zx\")\n"
"// 0 damage taken, 1 enemy health, 2 magic cost, 3 invincibility after a hit,\n"
"// 4 xp kept on game over, 5 lives after continue, 6 low health beep, 7 knockback\n"
"ZX_COUNT  = 16;\n"
"zx_val[15] = 0; // xp drain on hit: 0 normal, 1 half, 2 none\n"
"zx_val[14] = 0; // reduced flashing: 0 off, 1 on. See zx_calm()\n"
"zx_val[13] = 0; // lava and water rescue: 0 off, 1 on. See zx_rescue()\n"
"zx_val[12] = 0; // gameplay preset: 0 Z2E stock (Hoverbat's values, rows locked), 1 custom\n"
"zx_val[11] = 0; // integer scale: 0 off, 1 on\n"
"zx_val[10] = 1; // screen filter: 0 original, 1 smooth pixels\n"
"zx_val[9] = 0; // picture width: 0 auto, 1 16:9, 2 4:3, 3 8:7, 4 1:1\n"
"zx_val[8] = 0; // hotkey button: 0 select, 1 L2, 2 R2, 3 L3, 4 R3, 5 off\n"
"zx_val[7] = 0; // knockback: 0 normal, 1 low, 2 none\n"
"zx_qs           = 0;     // quick spell slot (spell bit), cast with R1\n"
"zx_shot_request = false; // a screenshot was requested\n"
"zx_state_pending = false; // a load state is waiting to place Link\n"
"zx_state_wait = 0;\n"
"zx_width_pending = false; // a picture width change is waiting, see zx_set_width()\n"
"zx_state_rm = \"\";\n"
"zx_state_x = 0;\n"
"zx_state_y = 0;\n"
"zx_show_fps = false; // ZX: FPS counter\n"
"zx_touch_pause = false; // ZX: paused by the touch controls menu\n"
"zx_shaders_off  = false; // hotkey toggle for the graphics effects\n"
"zx_val[0] = 1; // 0 half, 1 normal, 2 double\n"
"zx_val[1] = 1; // 0 half, 1 normal, 2 double\n"
"zx_val[2] = 2; // 0 none, 1 half, 2 normal\n"
"zx_val[3] = 1; // 0 double, 1 normal, 2 half\n"
"zx_val[4] = 1; // 0 none, 1 25%, 2 50%, 3 100%\n"
"zx_val[5] = 0; // 0 three, 1 five, 2 nine\n"
"zx_val[6] = 4; // 0 off, 1 visual, 2 low, 3 medium, 4 normal\n"
"zx_iframes_hi = 2; // flashing range top for iframes_timer\n"
"for(var _zi=0; _zi<ZX_COUNT; _zi++){zx_stock[_zi] = zx_val[_zi]; zx_cust[_zi] = zx_val[_zi];} // ZX: Z2E stock values, and the custom ones kept while stock is on\n"
"zx_note   = \"\"; // ZX: short on-screen note, e.g. STATE SAVED\n"
"zx_note_t = 0;\n")])

patch('save_game_pref.gml', [(
"_dm_save_data[?STR_Frenzy+STR_Stab]                     = g.mod_StabFrenzy;\n",
"_dm_save_data[?STR_Frenzy+STR_Stab]                     = g.mod_StabFrenzy;\n"
"for(_i=0; _i<g.ZX_COUNT; _i++) _dm_save_data[?\"_ZX_\"+string(_i)] = g.zx_val[_i]; // ZX\n"
"_dm_save_data[?\"_ZX_VER\"] = 2; // ZX\n"
"_dm_save_data[?\"_ZX_QS\"] = g.zx_qs; // ZX\n"
"for(_i=0; _i<g.ZX_COUNT; _i++) if (zx_in_preset(_i)) _dm_save_data[?\"_ZX_C\"+string(_i)] = g.zx_cust[_i]; // ZX: custom gameplay values\n")])

patch('load_game_pref.gml', [(
"if(!is_undefined(_val)) g.mod_StabFrenzy = _val;\n",
"if(!is_undefined(_val)) g.mod_StabFrenzy = _val;\n"
"\n"
"for(var _zi=0; _zi<g.ZX_COUNT; _zi++) // ZX\n"
"{\n"
"    _val = _dm_FILE_DATA[?\"_ZX_\"+string(_zi)];\n"
"    if(!is_undefined(_val)) g.zx_val[_zi] = _val;\n"
"}\n"
"if (g.zx_val[10]>1) g.zx_val[10] = 1; // ZX: the other filters were removed\n"
"if (is_undefined(_dm_FILE_DATA[?\"_ZX_VER\"]) \n"
"&& !is_undefined(_dm_FILE_DATA[?\"_ZX_6\"]) \n"
"&&  g.zx_val[6]>0 ) g.zx_val[6]++; // ZX: VISUAL was added as beep state 1\n"
"var _zx_custom = false; // ZX: gameplay preset\n"
"for(var _zi=0; _zi<g.ZX_COUNT; _zi++)\n"
"{\n"
"    if(!zx_in_preset(_zi)) continue;//_zi\n"
"    if (g.zx_val[_zi]!=g.zx_stock[_zi]) _zx_custom = true;\n"
"    g.zx_cust[_zi] = g.zx_val[_zi];\n"
"    _val = _dm_FILE_DATA[?\"_ZX_C\"+string(_zi)];\n"
"    if(!is_undefined(_val)) g.zx_cust[_zi] = _val;\n"
"}\n"
"if (is_undefined(_dm_FILE_DATA[?\"_ZX_12\"])) g.zx_val[12] = _zx_custom; // older saves: custom only if something was changed\n"
"if(!g.zx_val[12]) for(_zi=0; _zi<g.ZX_COUNT; _zi++) if (zx_in_preset(_zi)) g.zx_val[_zi] = g.zx_stock[_zi];\n"
"_val = _dm_FILE_DATA[?\"_ZX_QS\"]; // ZX\n"
"if(!is_undefined(_val)) g.zx_qs = _val;\n"
"zx_apply();\n")])

# ---------------------------------------------------------------- options menu
ROWS = [
 ('PRESETS', 12, ['Z2E STOCK','CUSTOM'], ['Z2E STOCK: THE ORIGINAL ZELDA II ENHANCED SETTINGS', 'CUSTOM: CHANGE EACH SETTING BELOW']),
 ('-DIFFICULTY-', -1, [], []),
 ('DAMAGE TAKEN', 0, ['HALF','NORMAL','DOUBLE'], ['HOW MUCH DAMAGE ENEMIES DO TO YOU']),
 ('ENEMY HEALTH', 1, ['HALF','NORMAL','DOUBLE'], ['HOW MANY HITS ENEMIES CAN TAKE']),
 ('MAGIC COST', 2, ['NONE','HALF','NORMAL'], ['HOW MUCH MAGIC EACH SPELL USES']),
 ('INVINCIBILITY AFTER A HIT', 3, ['DOUBLE','NORMAL','HALF'], ['HOW LONG YOU CANNOT BE HURT AFTER TAKING A HIT']),
 ('XP KEPT ON GAME OVER', 4, ['NONE','25%','50%','100%'], ['HOW MUCH EXPERIENCE YOU KEEP AFTER A GAME OVER', '25% IS THE DEFAULT']),
 ('SOME ENEMIES DRAIN XP ON HIT', 15, ['NORMAL','HALF DRAIN','NO DRAIN'], ['NORMAL: THEY TAKE 10 OR 20 XP PER HIT', 'HALF DRAIN: 5 OR 10 XP']),
 ('LIVES AFTER CONTINUE', 5, ['3','5','9'], ['LIVES WHEN STARTING OR CONTINUING A GAME']),
 ('LAVA & WATER RESCUE', 13, ['OFF','ON'], ['ON: FALLING IN COSTS SOME HEALTH AND A FAIRY CARRIES YOU BACK', 'OFF: FALLING IN TAKES A LIFE']),
 ('-ACCESSIBILITY-', -1, [], []),
 ('REDUCED FLASHING', 14, ['OFF','ON'], ['ON: SPELLS, HITS, BOSS EXPLOSIONS AND FALLS NO LONGER FLASH']),
 ('LOW HEALTH WARNING', 6, ['OFF','VISUAL','LOW','MEDIUM','NORMAL'], ['VISUAL: A HEART FLASHES ABOVE YOU INSTEAD OF A BEEP', 'LOW, MEDIUM, NORMAL: BEEP VOLUME']),
 ('KNOCKBACK', 7, ['NORMAL','LOW','NONE'], ['HOW FAR YOU ARE PUSHED BACK WHEN HIT']),
 ('BACK', -2, [], ['RETURN TO MAIN MENU']),
 ('-DISPLAY-', -1, [], [], 1),
 ('PICTURE WIDTH', 9, ['AUTO','16:9','4:3','8:7','1:1'], ['AUTO FILLS THE SCREEN OF THIS DEVICE'], 1),
 ('SCREEN FILTER', 10, ['ORIGINAL','SMOOTH PIXELS'], ['SMOOTH PIXELS: EVEN PIXEL SIZES WITHOUT BLUR'], 1),
 ('INTEGER SCALE', 11, ['OFF','ON'], ['WHOLE PIXELS ONLY, MAY ADD BORDERS'], 1),
 ('BACK', -2, [], ['RETURN TO MAIN MENU'], 1),
]
blk = ["", "", "", "",
"// ------------------------------------------------------------",
"// ZX: DIFFICULTY & ACCESSIBILITY page",
"// ------------------------------------------------------------",
"_i = -1;",
"_dk0 = \"Zx\";",
"Zx_row_idx[0] = -1;"]
for row in ROWS:
    text, idx, states, desc = row[:4]
    page = row[4] if len(row) > 4 else 0
    blk += ["_j=0; _k=0;", "++_i;", "Zx_row_idx[_i] = %d;" % idx, "Zx_row_page[_i] = %d;" % page,
            "_dk2 = _dk0+hex_str(_i);",
            "dm_options[?_dk2+STR_Font]                         = FONT2;",
            "dm_options[?_dk2+STR_Option+STR_Text]              = \"%s\";" % text]
    for s in states: blk.append("dm_options[?_dk2+STR_State+hex_str(_j++)+STR_Text] = \"%s\";" % s)
    for d in desc: blk.append("dm_options[?_dk2+STR_Description+hex_str(_k++)]    = \"%s\";" % d)
    blk.append("//                                                                          //")
blk += ["", "OptionsMenu_Create_1(_dk0, _i+1);", "Zx_cursor = 1;", "Zx_page = 0; // 0: Difficulty & Accessibility, 1: Display", ""]

patch('OptionsMenu_Create.gml', [
("menu_state_OTHER         = _a++;\n",
 "menu_state_OTHER         = _a++;\nmenu_state_ZX            = _a++; // ZX: Difficulty & Accessibility\n"),
("MainOption_OTHER             = ds_grid_width(MainOptions_dg);\n",
 "MainOption_DISPLAY           = ds_grid_width(MainOptions_dg); // ZX\n"
 "ds_grid_resize(MainOptions_dg, ds_grid_width(MainOptions_dg)+1,MainOptions_dg_H);\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,0] = \"DISPLAY\";\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,1] = FONT2;\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,2] = \"PICTURE WIDTH, SCREEN FILTER\";\n"
 "//                                                                          //\n"
 "MainOption_ZX                = ds_grid_width(MainOptions_dg); // ZX\n"
 "ds_grid_resize(MainOptions_dg, ds_grid_width(MainOptions_dg)+1,MainOptions_dg_H);\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,0] = \"GAMEPLAY & ACCESSIBILITY\";\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,1] = FONT2;\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,2] = \"DAMAGE, ENEMY HEALTH, MAGIC COST, LIVES, LOW HEALTH WARNING, KNOCKBACK\";\n"
 "//                                                                          //\n"
 "MainOption_OTHER             = ds_grid_width(MainOptions_dg);\n"),
# ZX: DEV TOOLS moves below OTHER
("MainOption_DEV_TOOLS         = ds_grid_width(MainOptions_dg);\n"
 "ds_grid_resize(MainOptions_dg, ds_grid_width(MainOptions_dg)+1,MainOptions_dg_H);\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,0] = \"DEV TOOLS\";\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,1] = FONT2;\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,2] = \"VARIOUS DEVELOPMENT TOOLS: APP PERFORMANCE, HITBOXES, XY COORDS, ETC...\";\n"
 "//                                                                          //\n"
 ,""),
("MainOption_RANDO             = ds_grid_width(MainOptions_dg);\n",
 "MainOption_DEV_TOOLS         = ds_grid_width(MainOptions_dg);\n"
 "ds_grid_resize(MainOptions_dg, ds_grid_width(MainOptions_dg)+1,MainOptions_dg_H);\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,0] = \"DEV TOOLS\";\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,1] = FONT2;\n"
 "MainOptions_dg[#ds_grid_width(MainOptions_dg)-1,2] = \"VARIOUS DEVELOPMENT TOOLS: APP PERFORMANCE, HITBOXES, XY COORDS, ETC...\";\n"
 "//                                                                          //\n"
 "MainOption_RANDO             = ds_grid_width(MainOptions_dg);\n"),
("InputConfigOption_JUMP    = _a++; // NES A\n",
 "InputConfigOption_JUMP    = _a++; // NES A\nInputConfigOption_HOTKEY  = _a++; // ZX: hotkey button\n"),
("dg_InputConfigOptions[#_i,0] = \"JUMP\";\ndg_InputConfigOptions[#_i,1] = _font;\n",
 "dg_InputConfigOptions[#_i,0] = \"JUMP\";\ndg_InputConfigOptions[#_i,1] = _font;\n"
 "                       _i=InputConfigOption_HOTKEY; // ZX\n"
 "dg_InputConfigOptions[#_i,0] = \"HOTKEY\";\ndg_InputConfigOptions[#_i,1] = _font;\n"),
("OptionsMenu_Create_1(_dk0, _i+1);\nOther_cursor = 0;\n",
 "OptionsMenu_Create_1(_dk0, _i+1);\nOther_cursor = 0;\n" + "\n".join(blk) + "\n"),
])

# ZX: on Android the window settings do nothing, OTHER and DEV TOOLS live inside the
# Difficulty & Accessibility page, and RANDO only shows for a randomized save file.
patch('OptionsMenu_option_is_avail.gml', [(
"        case MainOption_FULLSCREEN:    {return true; break;}\n",
"        case MainOption_FULLSCREEN:    {return os_type!=os_android; break;}\n"),(
"        case MainOption_APP_SCALE:     {return true; break;}\n",
"        case MainOption_APP_SCALE:     {return os_type!=os_android; break;}\n"),(
"        case MainOption_DEV_TOOLS:     {return true; break;}\n",
"        case MainOption_DEV_TOOLS:     {return true; break;} // ZX\n"),(
"        case MainOption_OTHER:         {return true; break;}\n",
"        case MainOption_DISPLAY:       {return true; break;}\n"
"        case MainOption_ZX:            {return true; break;}\n"
"        case MainOption_OTHER:         {return true; break;}\n"),(
"        case MainOption_RANDO:         {return true; break;}\n",
"        case MainOption_RANDO:         {return os_type!=os_android || zx_is_rando(); break;}\n"),(
"        case DevTools.BGR_COLOR:      {return true; break;}\n",
"        case DevTools.BGR_COLOR:      {return os_type!=os_android; break;} // ZX\n"),(
"        case DevTools.ROOM_COLOR:     {return true; break;}\n",
"        case DevTools.ROOM_COLOR:     {return os_type!=os_android; break;} // ZX\n")])

# ZX: Dev Tools page, tighter lines so it fits the window
patch('OptionsMenu_Draw_DevTools.gml', [(
"var _DIST1 = $4; // line spacing\n",
"var _DIST1 = $2; // line spacing. ZX: was $4, the page ran past the window\n")])

patch('OptionsMenu_Main_update.gml', [(
"    // ---------------------------------------------------------\n    case MainOption_OTHER:{\n",
"    // ---------------------------------------------------------\n"
"    case MainOption_DISPLAY:\n"
"    case MainOption_ZX:{ // ZX: Display, Difficulty & Accessibility\n"
"    if (timer) break;\n"
"    \n"
"    if (_InputConfirm_pressed2)\n"
"    {\n"
"        Zx_page = (MainOption==MainOption_DISPLAY);\n"
"        for(Zx_cursor=0; Zx_cursor<val(dm_options[?\"Zx\"+STR_Count]); Zx_cursor++){if (Zx_row_page[Zx_cursor]==Zx_page && Zx_row_idx[Zx_cursor]!=-1) break;}\n"
"        aud_play_sound(CONFIRM_SOUND1);\n"
"        timer = DURATION1;\n"
"        menu_state = menu_state_ZX;\n"
"        exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!\n"
"    }\n"
"    break;}//case MainOption_ZX\n"
"    \n"
"    // ---------------------------------------------------------\n    case MainOption_OTHER:{\n")])

patch('update_OptionsMenu.gml', [(
"            case   menu_state_OTHER:        {OptionsMenu_Other_update();       break;}\n",
"            case   menu_state_OTHER:        {OptionsMenu_Other_update();       break;}\n"
"            case   menu_state_ZX:           {OptionsMenu_Zx_update();          break;}\n"),
("Input.GP_Other2_pressed); // Other3: BumperL, Other4: BumperR, Other2: xbox-Y\n",
"Input.GP_Other2_pressed); // Other3: BumperL, Other4: BumperR, Other2: xbox-Y\n"
"    if (Input.zx_hk_held) OpenClose_Key_pressed = false; // ZX: hotkey combos do not open this menu\n")])

patch('OptionsMenu_Draw.gml', [
("    case   menu_state_OTHER:        {_text=\"OTHER\"; break;}\n",
 "    case   menu_state_OTHER:        {_text=\"OTHER\"; break;}\n"
 "    case   menu_state_ZX:           {if (Zx_page) _text=\"DISPLAY\"; else _text=\"GAMEPLAY\"; break;}\n"),
("case   menu_state_OTHER:        {OptionsMenu_Draw_Other(_y+4);        break;}//case menu_state_OTHER\n",
 "case   menu_state_OTHER:        {OptionsMenu_Draw_Other(_y+4);        break;}//case menu_state_OTHER\n"
 "case   menu_state_ZX:           {OptionsMenu_Draw_Zx(_y+4);           break;}//case menu_state_ZX\n"),
])

patch('udp_OptionsMenu.gml', [(
"|| menu_state==menu_state_OTHER;",
"|| menu_state==menu_state_OTHER || menu_state==menu_state_ZX;"),(
"drawX = clamp(drawX, ((viewXL()>>3)<<3)+($4<<3), (((viewXR()>>3)<<3)-($4<<3)) - (draw_clms_count<<3));\n",
"drawX = clamp(drawX, ((viewXL()>>3)<<3)+($4<<3), (((viewXR()>>3)<<3)-($4<<3)) - (draw_clms_count<<3));\n"
"if (viewW() < (draw_clms_count<<3)+($8<<3)) drawX = viewXL() + ((viewW()-(draw_clms_count<<3))>>1); // ZX: narrow picture, centre the menu\n")])

patch('get_menu_x.gml', [(
"if (g.rm_pages_x>=2)",
"if (g.rm_pages_x>=2 && viewW()>=$160) // ZX: on a narrow picture the shifted window would run off the right edge")])

# ---------------------------------------------------------------- gameplay hooks
patch('PC_take_damage.gml', [
("    f.xpDrain = g.dl_XP_DRAIN[|_INST.xp_drain];\n",
 "    f.xpDrain = g.dl_XP_DRAIN[|_INST.xp_drain];\n"
 "    if (g.zx_val[15]==1) f.xpDrain = f.xpDrain>>1; // ZX: xp drain half\n"
 "    if (g.zx_val[15]==2) f.xpDrain = 0;            // ZX: xp drain none\n"),
("if (g.DevTools_state)\n",
 "if (_damage>0 && _damage<$FF) // ZX: damage taken\n"
 "{\n"
 "    switch(g.zx_val[0]){\n"
 "    case 0:{_damage = max(1, _damage>>1); break;}\n"
 "    case 2:{_damage = _damage<<1;         break;}\n"
 "    }\n"
 "}\n"
 "\n"
 "if (g.DevTools_state)\n"),
("    iframes_timer = 4;\n",
 "    iframes_timer = 4;\n"
 "    if (g.zx_val[3]==0) iframes_timer = 8; // ZX: invincibility after a hit\n"
 "    if (g.zx_val[3]==2) iframes_timer = 2; // ZX\n"
 "    g.zx_iframes_hi = max(2, iframes_timer-2); // ZX: flash for the whole time\n"),
("        pushback_pc(_INST.x, _AMOUNT);\n",
 "        if (g.zx_val[7]==1) _AMOUNT = _AMOUNT>>1; // ZX: knockback low\n"
 "        if (g.zx_val[7]==2) {_AMOUNT = 0; hspd = 0;} // ZX: knockback none, stop in place\n"
 "        pushback_pc(_INST.x, _AMOUNT);\n"),
("            hspd = ($A * -xScale) &$FF;\n",
 "            if (g.zx_val[7]==0) hspd = ($A * -xScale) &$FF;\n"
 "            if (g.zx_val[7]==1) hspd = ($5 * -xScale) &$FF; // ZX: knockback low\n"
"            if (g.zx_val[7]==2) hspd = 0; // ZX: knockback none\n"),
("        if(!is_fairy)\n",
 "        if(!is_fairy \n"
 "        &&  g.zx_val[7]!=2 ) // ZX: knockback none, no hop\n"),
])

patch('damage_gob.gml', [(
"        hp-=argument1;\n",
"    var _ZX_DMG = argument1; // ZX: enemy health\n"
"    if (_ZX_DMG>0 && _ZX_DMG<$FF)\n"
"    {\n"
"        if (g.zx_val[1]==0) _ZX_DMG = _ZX_DMG<<1;\n"
"        if (g.zx_val[1]==2) _ZX_DMG = max(1, (_ZX_DMG+1)>>1);\n"
"    }\n"
"        hp-=_ZX_DMG;\n")])

patch('get_spell_cost.gml', [(
"return _return;",
"if (g.zx_val[2]==0) _return = 0;          // ZX: magic cost none\n"
"if (g.zx_val[2]==1) _return = _return>>1; // ZX: magic cost half\n"
"return _return;")])

patch('update_low_hp_sound.gml', [(
"                aud_play_sound(  get_audio_theme_track(dk_LowHPBeep));\n",
"                var _ZX_SND = get_audio_theme_track(dk_LowHPBeep); // ZX: low health beep volume\n"
"                if (g.zx_val[6]>=2) // 0 off, 1 visual\n"
"                {\n"
"                    var _ZX_VOL = val(dm[?audio_get_name(_ZX_SND)+STR_Volume], 1);\n"
"                    if (g.zx_val[6]==2) _ZX_VOL *= 0.3;\n"
"                    if (g.zx_val[6]==3) _ZX_VOL *= 0.6;\n"
"                    aud_play_sound(_ZX_SND, -1, -1, _ZX_VOL);\n"
"                }\n")])

patch('PC_update_2a.gml', [(
"    if(!inRange(iframes_timer,1,2)  // if 0,3,4\n",
"    if(!iframes_timer) g.zx_iframes_hi = 2; // ZX\n"
"    if(!inRange(iframes_timer,1,g.zx_iframes_hi)  // if 0,3,4   ZX: top of range can be higher\n"
"    ||  g.zx_val[14]                // ZX: reduced flashing, see-through in PC_draw() instead of blinking\n")])

patch('PC_draw.gml', [(
"    draw_surface_ext(_SURF, Draw_surface_xl,Draw_surface_yt, Draw_xscale2,Draw_yscale2, Draw_rotation2, c_white,1);\n",
"    var _ZX_ALPHA = 1;\n"
"    if (g.zx_val[14] && inRange(iframes_timer,1,g.zx_iframes_hi)) _ZX_ALPHA = 0.5; // ZX: reduced flashing, see-through while invincible\n"
"    draw_surface_ext(_SURF, Draw_surface_xl,Draw_surface_yt, Draw_xscale2,Draw_yscale2, Draw_rotation2, c_white,_ZX_ALPHA);\n"),(
"//dev_create_pc_skin_sprite();\n",
"// ZX: visual low health warning. A heart flashes above the player.\n"
"if (g.zx_val[6]==1 \n"
"&&  g.room_type==\"A\" \n"
"&& !g.game_end_state \n"
"&&  f.hp>0 \n"
"&&  f.hp<Audio.LowHPSound_HP_AMT \n"
"&&  (g.counter1&$10) )\n"
"{\n"
"    draw_sprite_(spr_zx_half_heart,0, x, y-hh_-8); // full colour, no palette\n"
"}\n"
"\n"
"//dev_create_pc_skin_sprite();\n")])

# ---------------------------------------------------------------- lava and water rescue
# The game already carries Link back to solid ground if he has the rescue fairy. The option does the same.
patch('PC_update_1c.gml', [(
"        var _FAIRY1 = f.items&ITM_FRY1;\n",
"        var _FAIRY1 = zx_rescue(); // ZX: was f.items&ITM_FRY1\n")])

patch('PC_update_1.gml', [(
"        if (f.items&ITM_FRY1 \n",
"        if (zx_rescue() \n"),(
"if (f.items&ITM_FRY1)\n",
"if (zx_rescue()) // ZX: was f.items&ITM_FRY1\n")])

# ---------------------------------------------------------------- reduced flashing
# zx_calm(steady, flashing) gives the steady value while the option is on.
patch('PC_udp.gml', [(
"    if(!(f.items&ITM_FRY1) \n",
"    if(!zx_rescue()  // ZX: was f.items&ITM_FRY1\n"),(
"p.dg_PI_SEQ[#is_cucco, (stun_timer>>1)&$3];",
"p.dg_PI_SEQ[#is_cucco, zx_calm(2,(stun_timer>>1)&$3)];"),(
"other.can_draw_self && g.counter1&$1;",
"other.can_draw_self && zx_calm(1,g.counter1&$1);")])

# whole screen: spell flash, boss explosion, death, falling between rooms
patch('update_Pallete_1a.gml', [(
"    _idx = (SpellFlash_PC_timer-1)&$3;\n",
"    _idx = zx_calm(2, (SpellFlash_PC_timer-1)&$3);\n"),(
"    if (Flash_Bgr_timer \n    ||  Flash_Bgr_timer2 ) // for Ganon3 spell and boss explosion\n",
"    if (zx_calm(0, Flash_Bgr_timer || Flash_Bgr_timer2)) // for Ganon3 spell and boss explosion. ZX: the background stays as it is\n")])
patch('DeathScreen_Draw.gml', [(
"    if (p.BackgroundFlash_setting==1) set_background_color(p.dg_color_seq[#0,g.counter1&$3]);\n",
"    if (g.zx_val[14]) set_background_color(p.C_GRY4); // ZX: reduced flashing\n"
"    else if (p.BackgroundFlash_setting==1) set_background_color(p.dg_color_seq[#0,g.counter1&$3]);\n")])
patch('FallScene_update.gml', [(
"            _idx   = (_idx+_ANIM_DIR+_COUNT) mod _COUNT;\n",
"            _idx   = zx_calm(0, (_idx+_ANIM_DIR+_COUNT) mod _COUNT);\n")])

# characters, projectiles and items that cycle through colors
patch('GO_update_pal_flash.gml', [(
"return p.dg_PI_SEQ[#0,_TIME&$3] + p.PI_LIT1;",
"return p.dg_PI_SEQ[#0,zx_calm(0,_TIME&$3)] + p.PI_LIT1;")])
CYC1 = ("(g.counter1>>1)&$3", "zx_calm(2,(g.counter1>>1)&$3)")
STUN = ("(stun_timer>>1)&$3", "zx_calm(2,(stun_timer>>1)&$3)")
patch('Ganon1_draw.gml', [("((g.counter1>>1)&$3)", "zx_calm(0,(g.counter1>>1)&$3)")])
patch('Ganon2_udp.gml', [("((g.counter1>>1)&$3)", "zx_calm(0,(g.counter1>>1)&$3)")])
patch('Ganon2_draw.gml', [STUN + ('all',), ("    &&  g.counter1&$1 )\n", "    &&  zx_calm(1,g.counter1&$1) )\n", 'all')])
patch('Ganon3_draw.gml', [STUN,
("[#4,max(0,p.SpellFlash_GOB_timer-1)&$3]", "[#4,zx_calm(2,max(0,p.SpellFlash_GOB_timer-1)&$3)]"),
("p.dg_PI_SEQ[#0,(g.counter1>>1)&$3]", "p.dg_PI_SEQ[#0,zx_calm(2,(g.counter1>>1)&$3)]"),
("global.PI_MOB_ORG + ((g.counter1>>1)&$3)", "global.PI_MOB_ORG + zx_calm(0,(g.counter1>>1)&$3)")])
patch('ShadowBoss_udp.gml', [("if ((g.boss_stun_timer>>1)&$1)", "if (zx_calm(g.boss_stun_timer>0,(g.boss_stun_timer>>1)&$1))")])
patch('TonnA_draw.gml', [("switch((stun_timer>>1)&$3){", "switch(zx_calm((stun_timer>0)*2,(stun_timer>>1)&$3)){")])
patch('SpikeBall1_udp.gml', [("    var _SEQ_IDX = (g.counter1>>1)&$3;", "    var _SEQ_IDX = zx_calm(0,(g.counter1>>1)&$3);")])
patch('Barrier_draw.gml', [("var _IDX = (g.counter1>>2)&$3;", "var _IDX = zx_calm(0,(g.counter1>>2)&$3);"), CYC1])
patch('Barrier2_udp.gml', [("if ((g.counter1>>2)&$1)", "if (zx_calm(0,(g.counter1>>2)&$1))")])
patch('CrystalHolder_update.gml', [("dl_COLOR_ID[|Flash_timer&$3]", "dl_COLOR_ID[|zx_calm(1,Flash_timer&$3)]")])
patch('HUD_Step.gml', [("(p.SpellReady_flash_timer-1)&$3", "zx_calm(2,(p.SpellReady_flash_timer-1)&$3)")])
patch('Overworld_udp.gml', [("(Warp_timer>>2)&$3", "zx_calm(2,(Warp_timer>>2)&$3)")])
patch('Boss_HPBar_udp.gml', [("if (HPBar_timer&$4)", "if (zx_calm(HPBar_timer>0,HPBar_timer&$4))")])
patch('ContinueSaveScreen_draw.gml', [("&&  counter&$4 )", "&&  zx_calm(1,counter&$4) )")])
patch('triforce_pal_update.gml', [("(g.counter1>>2)&$3", "zx_calm(0,(g.counter1>>2)&$3)")])
patch('Cutscene_MoaiOpenMouth_1_draw.gml', [("(dg_TurnedIn[#_i,2]>>1) &$3", "zx_calm(2,(dg_TurnedIn[#_i,2]>>1) &$3)")])
for f in ('FileSelect_build_surfaces_2.gml', 'FileSelect_Draw_RandoState_OTHER.gml', 'FileSelect_draw_savefile_rando_info.gml'):
    patch(f, [CYC1])

# things that blink on and off stay visible
patch('Blooby_udp.gml', [("    can_draw_self = g.counter1&$1;\n", "    can_draw_self = zx_calm(1,g.counter1&$1);\n", 'all'),
("    if (g.counter1&$2) palidx_base", "    if (zx_calm(0,g.counter1&$2)) palidx_base", 'all')])
patch('Moa_udp.gml', [("can_draw_self = g.counter0&$1;", "can_draw_self = zx_calm(1,g.counter0&$1);")])
patch('Carock_update_2.gml', [("if (stun_timer&$1)\n", "if (zx_calm(0,stun_timer&$1))\n")])
patch('usd_Flame1.gml', [("!(g.counter1&_val);", "zx_calm(1,!(g.counter1&_val));")])
patch('usd_Flame2.gml', [("&&  g.counter1&_TIMING )", "&&  zx_calm(0,g.counter1&_TIMING) )")])
patch('Cutscene_ShadowBoss_2_update.gml', [
("            ||  g.counter1&$1 )  // Fade-in effect\n", "            ||  zx_calm(1,g.counter1&$1) )  // Fade-in effect\n"),
("Boss_can_draw = g.counter1&$1; // fade in\n", "Boss_can_draw = zx_calm(1,g.counter1&$1); // fade in\n"),
("        var _IDX = (g.cutscene_timer>>1)&$3;\n", "        var _IDX = zx_calm(0,(g.cutscene_timer>>1)&$3);\n"),
("        switch((g.cutscene_timer>>1)&$3){\n", "        switch(zx_calm(2,(g.cutscene_timer>>1)&$3)){\n"),
("        if (g.counter1 &  _TIMING \n", "        if (zx_calm(0,g.counter1 &  _TIMING) \n")])

# ---------------------------------------------------------------- touch menu pause
# The Android touch controls hold key X while their menu or layout editor is open.
patch('update_app_pause.gml', [(
"with(Input)\n{\n    g.app_adv_frame",
"// ZX: the touch controls menu pauses the game by holding key X\n"
"if (keyboard_check(ord(\"X\")))\n"
"{\n"
"    if(!g.app_paused){g.app_paused = true; g.zx_touch_pause = true;}\n"
"}\n"
"else if (g.zx_touch_pause)\n"
"{\n"
"    g.zx_touch_pause = false;\n"
"    g.app_paused     = false;\n"
"}\n"
"\n"
"with(Input)\n{\n    g.app_adv_frame")])

patch('dev_draw_app_paused_icon.gml', [(
"if (g.app_paused)\n",
"if (g.app_paused \n&& !g.zx_touch_pause ) // ZX: no icon under the touch menu\n")])

# ---------------------------------------------------------------- hotkeys, screenshots, quick spell
patch('OptionsMenu_Draw_InputConfig.gml', [(
"        _text = val(Input.Buttons_dm[?string(_val)+STR_Name], \"BUTTON\");\n",
"        _text = val(Input.Buttons_dm[?string(_val)+STR_Name], \"BUTTON\");\n"
"        if (_i==InputConfigOption_HOTKEY) _text = zx_hotkey_name(); // ZX\n")])

patch('OptionsMenu_InputConfig_update.gml', [(
"                    default:{\n                    aud_play_sound(CONFIRM_SOUND1);\n",
"                    case InputConfigOption_HOTKEY:{ // ZX: cycle the hotkey button\n"
"                    g.zx_val[8] = (g.zx_val[8]+1) mod 6;\n"
"                    save_game_pref();\n"
"                    aud_play_sound(CONFIRM_SOUND1);\n"
"                    timer = DURATION1;\n"
"                    break;}//switch(InputConfigOption)\n"
"                    \n"
"                    default:{\n                    aud_play_sound(CONFIRM_SOUND1);\n")])

patch('Surface_Draw_End.gml', [(None,
"\n// ZX: small FPS counter, top left of the view (hotkey + Y)\n"
"if (instance_exists(g) \n"
"&&  g.zx_show_fps )\n"
"{\n"
"    var _ZX_TEXT = \"FPS \"+string(fps);\n"
"    draw_sprite_(spr_1x1_WHT,0, viewXL()+2,viewYT()+2, -1, (string_length(_ZX_TEXT)*8)+4,12, c_black);\n"
"    draw_text_(viewXL()+4,viewYT()+4, _ZX_TEXT, spr_Font1, global.PI_GUI1);\n"
"    pal_swap_reset();\n"
"}\n"
"\n// ZX: short note, top centre of the view (save state, load state)\n"
"if (instance_exists(g) \n"
"&&  g.zx_note_t>0 )\n"
"{\n"
"    g.zx_note_t--;\n"
"    var _ZX_NW = string_length(g.zx_note)*8;\n"
"    var _ZX_NX = ((viewXC()-(_ZX_NW>>1))>>1)<<1;\n"
"    draw_sprite_(spr_1x1_WHT,0, _ZX_NX-2,viewYT()+2, -1, _ZX_NW+4,12, c_black);\n"
"    draw_text_(_ZX_NX,viewYT()+4, g.zx_note, spr_Font1, global.PI_GUI1);\n"
"    pal_swap_reset();\n"
"}\n")])

patch('Input_Create.gml', [(None,
"\n// ZX: hotkeys and quick spell button. See zx_hotkeys_update()\n"
"zx_hk_held    = false; // hotkey button is held\n"
"zx_hk_used    = false; // a combo was used during this hold\n"
"zx_hk_block   = false; // game buttons are ignored until released\n"
"zx_qs_pressed = false; // quick spell requested this frame\n"
"zx_dev_timer  = 0;     // frames UP has been held at the dev room window\n")])

patch('Input_update2a.gml', [(None,
"\nzx_hotkeys_update(); // ZX: hotkeys and quick spell button\n")])


patch('Surface_Step.gml', [(
"    if (RetroShaders_can_draw)\n    {\n        RetroShaders_u_dist_x",
"    if (g.zx_shaders_off) RetroShaders_can_draw = false; // ZX: hotkey toggle\n"
"    \n"
"    if (RetroShaders_can_draw)\n    {\n        RetroShaders_u_dist_x"),
(None,
"\n// ZX: DISPLAY > SCREEN FILTER. While a filter is on, Surface_Post_Draw() puts the picture on the screen\n"
"// and the game's own ways of doing that are switched off. HOTKEY + A turns the filter off and on.\n"
"zx_filter = 0;\n"
"if (instance_exists(g) \n"
"&& !g.zx_shaders_off \n"
"&&  shader_is_compiled(shd_zx_present) )\n"
"{\n"
"    zx_filter = (g.zx_val[10]>=1);\n"
"    if (g.zx_val[11]) zx_filter = 2; // integer scale\n"
"}\n"
"\n"
"if (zx_filter)\n"
"{\n"
"    zx_filter_was = true;\n"
"    RetroShaders_can_draw = false;\n"
"    if (global.application_surface_draw_enable_state)\n"
"    {\n"
"        global.application_surface_draw_enable_state = false;\n"
"        application_surface_draw_enable(false);\n"
"    }\n"
"}\n"
"else if (zx_filter_was)\n"
"{\n"
"    zx_filter_was = false;\n"
"    global.application_surface_draw_enable_state = !global.RetroShaders_enabled;\n"
"    application_surface_draw_enable(global.application_surface_draw_enable_state);\n"
"}\n")])

patch('Surface_Create.gml', [(None,
"\n// ZX: screen filter, see Surface_Step() and Surface_Post_Draw()\n"
"zx_filter     = 0;\n"
"zx_filter_was = false;\n")])

EVT = """    <event eventtype="8" enumb="77">
      <action>
        <libid>1</libid>
        <id>603</id>
        <kind>7</kind>
        <userelative>0</userelative>
        <isquestion>0</isquestion>
        <useapplyto>-1</useapplyto>
        <exetype>2</exetype>
        <functionname></functionname>
        <codestring></codestring>
        <whoName>self</whoName>
        <relative>0</relative>
        <isnot>0</isnot>
        <arguments>
          <argument>
            <kind>1</kind>
            <string>Surface_Post_Draw();
</string>
          </argument>
        </arguments>
      </action>
    </event>
  </events>
"""
patch('Surface.object.gmx', [("  </events>\n", EVT)], root=os.path.join(SRC, 'objects'))

NSH = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'new_shaders')
for f in sorted(os.listdir(NSH)):
    shutil.copyfile(os.path.join(NSH, f), os.path.join(SRC, 'shaders', f)); print('shader', f)


patch('Surface_Draw_GUI_Begin.gml', [(
"else if(!global.application_surface_draw_enable_state)\n",
"else if(!global.application_surface_draw_enable_state && !zx_filter) // ZX: a screen filter draws the picture itself\n"),(
"CamZoom_test1();\n",
"CamZoom_test1();\n"
"\n"
"\n"
"if (g.zx_shot_request) // ZX: screenshot of the game image, saved as a PNG in the save folder\n"
"{\n"
"    g.zx_shot_request = false;\n"
"    if (surface_exists(application_surface))\n"
"    {\n"
"        var _ZX_W = surface_get_width( application_surface);\n"
"        var _ZX_H = surface_get_height(application_surface);\n"
"        var _ZX_S = max(1, 1080 div _ZX_H);\n"
"        var _ZX_SRF = surface_create(_ZX_W*_ZX_S, _ZX_H*_ZX_S);\n"
"        surface_set_target(_ZX_SRF);\n"
"        draw_clear(c_black);\n"
"        draw_surface_ext(application_surface, 0,0, _ZX_S,_ZX_S, 0, c_white, 1);\n"
"        draw_set_colour_write_enable(false,false,false,true); // make the picture fully opaque\n"
"        draw_rectangle_colour(0,0, _ZX_W*_ZX_S,_ZX_H*_ZX_S, c_white,c_white,c_white,c_white, false);\n"
"        draw_set_colour_write_enable(true,true,true,true);\n"
"        surface_reset_target();\n"
"        var _ZX_D = date_current_datetime();\n"
"        var _ZX_NAME  = \"ZALiA_shot_\" + string(date_get_year(_ZX_D));\n"
"            _ZX_NAME += string_replace_all(string_format(date_get_month( _ZX_D),2,0),\" \",\"0\");\n"
"            _ZX_NAME += string_replace_all(string_format(date_get_day(   _ZX_D),2,0),\" \",\"0\") + \"_\";\n"
"            _ZX_NAME += string_replace_all(string_format(date_get_hour(  _ZX_D),2,0),\" \",\"0\");\n"
"            _ZX_NAME += string_replace_all(string_format(date_get_minute(_ZX_D),2,0),\" \",\"0\");\n"
"            _ZX_NAME += string_replace_all(string_format(date_get_second(_ZX_D),2,0),\" \",\"0\") + \".png\";\n"
"        surface_save(_ZX_SRF, _ZX_NAME);\n"
"        surface_free(_ZX_SRF);\n"
"    }\n"
"}\n")])

patch('update_cast_spell.gml', [(None,
"\n\n// ZX: quick spell slot. R1 casts the registered spell without changing the Select spell.\n"
"if (Input.zx_qs_pressed)\n"
"{\n"
"    Input.zx_qs_pressed = false;\n"
"    if (g.zx_qs \n"
"    &&  f.spells&g.zx_qs \n"
"    &&  global.pc.state \n"
"    && !(g.pc_lock&PC_LOCK_SPEL) \n"
"    && (!(g.spells_active&g.zx_qs) || g.zx_qs==SPL_LIFE || (g.zx_qs==SPL_FARY && g.CuccoSpell2_Acquired && g.CuccoSpell2_Option)) )\n"
"    {\n"
"        var _ZX_COST = get_spell_cost(g.zx_qs);\n"
"        if (f.mp-_ZX_COST >= 0)\n"
"        {\n"
"            var _ZX_SEL = g.spell_selected;\n"
"            var _ZX_RDY = g.spell_ready;\n"
"            adjust_stat(0, -min(f.mp, _ZX_COST));\n"
"            cast_spell(g.zx_qs);\n"
"            g.spell_selected = _ZX_SEL;\n"
"            if (_ZX_RDY!=g.zx_qs) g.spell_ready = _ZX_RDY;\n"
"        }\n"
"    }\n"
"}\n")])

patch('PauseMenu_update_2a.gml', [(
"    case state_SPELL: { // 1: state_SPELL\n",
"    case state_SPELL: { // 1: state_SPELL\n"
"    if ((Input.GP_Shoulder1R_pressed || keyboard_check_pressed(ord(\"Q\")))  // ZX: R1 (or the touch R1 button, key Q) registers the highlighted spell to the quick spell slot\n"
"    &&  f.spells&g.spell_selected )\n"
"    {\n"
"        if (g.zx_qs==g.spell_selected) g.zx_qs = 0; // pressing it again clears the slot\n"
"        else                           g.zx_qs = g.spell_selected;\n"
"        save_game_pref();\n"
"        aud_play_sound(get_audio_theme_track(dk_CursorSpellMenu));\n"
"    }\n"
"    \n")])

patch('PauseMenu_draw_spell.gml', [(
"// text --------------------------------\n",
"if (argument0>0  // ZX: mark the spell that is in the quick spell slot\n"
"&&  g.zx_qs==argument0 \n"
"&&  g.spell_selected!=argument0 )\n"
"{\n"
"    draw_text_(argument3+($01<<3)+1, argument4+($01<<3)+1, \"R\", spr_Font2, PI_MENU1);\n"
"}\n"
"\n"
"// text --------------------------------\n")])

patch('HUD_Draw.gml', [(
"if (SpellQueued_can_draw)\n",
"if (f.spells) // ZX: quick spell slot, top right of the HUD\n"
"{\n"
"    var _zx = XP_xl + $5C;\n"
"    var _zy = Levels_yt - 1;\n"
"    if (_zx+30>viewXL()+viewW()){_zx = viewXL()+viewW()-32; _zy = Levels_yt+20;} // narrow screens: under the HUD\n"
"    var _ZX_BLU = $EC3820;\n"
"    draw_sprite_(spr_1x1_WHT,0, _zx,  _zy,   -1, 30,30, _ZX_BLU);\n"
"    draw_sprite_(spr_1x1_WHT,0, _zx+1,_zy+1, -1, 28,28, p.C_WHT1);\n"
"    draw_sprite_(spr_1x1_WHT,0, _zx+2,_zy+2, -1, 26,26, _ZX_BLU);\n"
"    draw_sprite_(spr_1x1_WHT,0, _zx+3,_zy+3, -1, 24,24, $200C08);\n"
"    for(_i=0; _i<4; _i++)\n"
"    {   // corners\n"
"        draw_sprite_(spr_1x1_WHT,0, _zx+((_i&1)*26),  _zy+((_i>>1)*26),   -1, 4,4, p.C_WHT1);\n"
"        draw_sprite_(spr_1x1_WHT,0, _zx+((_i&1)*26)+1,_zy+((_i>>1)*26)+1, -1, 2,2, p.C_RED3);\n"
"    }\n"
"    if (g.zx_qs \n"
"    &&  f.spells&g.zx_qs )\n"
"    {\n"
"        var _zcol = c_white; // full colour icons: no palette swap, dim with a tint\n"
"             if (f.mp-get_spell_cost(g.zx_qs)<0) _zcol = $505050;\n"
"        else if (g.spells_active&g.zx_qs && g.zx_qs!=SPL_LIFE && !(g.zx_qs==SPL_FARY && g.CuccoSpell2_Acquired && g.CuccoSpell2_Option)) _zcol = $808080;\n"
"        pal_swap_reset();\n"
"        draw_sprite_(spr_zx_spell_icons, zx_spell_icon(g.zx_qs), _zx+3,_zy+3, -1, 1,1, _zcol);\n"
"        pal_swap_reset();\n"
"    }\n"
"    draw_sprite_(spr_1x1_WHT,0, _zx+20,_zy+28, -1, 16,10, p.C_WHT1);\n"
"    draw_sprite_(spr_1x1_WHT,0, _zx+21,_zy+29, -1, 14, 8, _ZX_BLU);\n"
"    draw_text_(_zx+22,_zy+30, \"R1\", spr_Font2, PI_MENU1);\n"
"    pal_swap_reset();\n"
"}\n"
"\n"
"if (SpellQueued_can_draw)\n")])

# ---------------------------------------------------------------- new sprites
NSP = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'new_sprites')
for f in sorted(os.listdir(NSP)):
    if f.endswith('.gmx'): shutil.copyfile(os.path.join(NSP, f), os.path.join(SRC, 'sprites', f)); print('sprite', f)
for f in sorted(os.listdir(os.path.join(NSP, 'images'))):
    shutil.copyfile(os.path.join(NSP, 'images', f), os.path.join(SRC, 'sprites', 'images', f))

# ---------------------------------------------------------------- new scripts
NEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'new_scripts')
for f in sorted(os.listdir(NEW)):
    shutil.copyfile(os.path.join(NEW, f), os.path.join(ORIG, '_new_' + f)) if False else None
    wr(os.path.join(S, f), open(os.path.join(NEW, f)).read())
    print('added', f)

# ---------------------------------------------------------------- picture width from the screen shape
# BASE_GAME_RESOLUTION_W becomes a variable, set at launch in obj_start_Create and changed by zx_set_width.
patch('obj_start_Create.gml', [(
"var _START_TIME = current_time;\n",
"var _START_TIME = current_time;\n"
"\n"
"// DISPLAY > PICTURE WIDTH. Kept in its own small file because it is needed before the preferences load.\n"
"// A change while the game runs goes through zx_set_width().\n"
"ini_open(\"ZALiA_zx_state.ini\");\n"
"global.zx_base_w = zx_calc_width(ini_read_real(\"display\", \"width\", 0));\n"
"ini_close();\n"),
(None,
"\n// ZX: match the drawing surface to the picture width\n"
"if (global.zx_base_w!=480)\n"
"{\n"
"    if (variable_global_exists(\"RetroShaders_enabled\")) update_shaders_surf_resize();\n"
"    else surface_resize(application_surface, BASE_GAME_RESOLUTION_W, BASE_GAME_RESOLUTION_H);\n"
"}\n")])

# Player skin colors: read back from the graphics chip once, on the first frame. Where that returns
# nothing the player stays solid black until a restart, so the built-in skins use a fixed table.
patch('p_Draw_1.gml', [(
"                        _val = surface_getpixel(_surf, _x,_y); // get the pixel color\n"
"                        _val = color_str(_val);\n",
"                        _val = zx_skin_palette(_sprite); // ZX: known colors of the built-in skins\n"
"                        if (_val!=\"\") _val = string_copy(_val, (((_j*3)+_k)*6)+1, 6);\n"
"                        else           _val = color_str(surface_getpixel(_surf, _x,_y)); // get the pixel color\n")])

# Name entry: the letter table is snapped to the 8 pixel grid, its cursor was not. They only lined up
# when half the picture width is a multiple of 8 (480, 288), not at 360 (4:3) or 312 (8:7).
patch('FileSelect_Create.gml', [(
"CURSOR_CHAR_X1  = xl + ($02<<3);\n"
"CURSOR_CHAR_X1 += $01<<3; // Ajustment Fix\n",
"CURSOR_CHAR_X1  = REGISTER_surf_DrawArea_XC - ((CharTable_Window_CLMS<<3)>>1); // ZX: same sum as the letter table in FileSelect_build_surfaces_1()\n"
"CURSOR_CHAR_X1  = (CURSOR_CHAR_X1>>3)<<3;\n"
"CURSOR_CHAR_X1 += $02<<3; // window border + text pad\n")])
# The file select screen keeps its layout for the whole session, so it is laid out again after a width change.
patch('FileSelect_Room_Start.gml', [(
"show_debug_message(\"FileSelect_Room_Start()\");\n",
"show_debug_message(\"FileSelect_Room_Start()\");\n"
"\n"
"if (MAIN_surf_W!=viewW()) // ZX: the picture width was changed since this was laid out\n"
"{\n"
"    FileSelect_End();    // frees the lists and surfaces\n"
"    FileSelect_Create();\n"
"}\n")])

# Rooms two pages wide (512) are locked to their centre for the 480 wide picture.
# A narrower picture would hide the sides, where the player enters, so it scrolls instead.
patch('g_Room_Start.gml', [(
"    ||  rm_pages_x==2 )\n",
"    ||  (rm_pages_x==2 && viewW()>=480) ) // ZX: a narrower picture scrolls across these rooms\n")])

# ---------------------------------------------------------------- dev room, Rare Candy NPC
patch('rm_data_init_Town_A.gml', [(
"//   --------------------------  76  --------------------------- \n//    \n",
"//   --------------------------  76  --------------------------- \n"
"//    ZX: secret dev room. Entered from house $75: hold UP for 3 seconds at the window above the table.\n"
"rm_num  = $76;\n"
"set_rm_data(area+hex_str(rm_num), MUS_HOUSE1, STR_Tile+area_TA+'088', STR_ow_axis+hex_str(0), STR_Town+_town_name1);\n"
"g.dm_rm[?rm+STR_Town+STR_House] = true;\n"
"\n"
"row3=row0+$17; y3=row3<<3;\n"
"                                _a=0;\n"
"data_NIAO_1a(rm+STR_NIAO+string(_a++),  $0000,1,Skull1_init,  global.PI_MOB_ORG,  $08<<3,(row0+$16)<<3, DEPTH_BG3+3);\n"
"data_NIAO_1a(rm+STR_NIAO+string(_a++),  $0000,1,Skull1_init,  global.PI_MOB_RED,  $0A<<3,(row0+$16)<<3, DEPTH_BG3+3);\n"
"data_NIAO_1a(rm+STR_NIAO+string(_a++),  $0000,1,Skull1_init,  global.PI_MOB_BLU,  $0B<<3,(row0+$16)<<3, DEPTH_BG3+3);\n"
"data_NIAO_1a(rm+STR_NIAO+string(_a++),  $0000,1,Skull1_init,  global.PI_MOB_ORG,  $1A<<3,(row0+$1A)<<3, DEPTH_BG3+3);\n"
"data_NIAO_1a(rm+STR_NIAO+string(_a++),  $0000,1,Skull1_init,  global.PI_MOB_BLU,  $1B<<3,(row0+$1A)<<3, DEPTH_BG3+3);\n"
"data_spawn(rm+STR_PRIO,NPC_D,$3,  $14<<3,y3,  dk_PI+hex_str(PIc),STR_Dialogue+DK0D02,STR_Sprite+STR_Bill); // Rare Candy man\n"
"\n"
"                                                              _exit=area_TA+'75'+EXL0_;\n"
"data_exit(EXL0,etA0,1,  CLM2,ROW0,  CLMS2,ROWS6,  CLM3,row3,  _exit); // LFT 0, back to the house\n"
"data_exit(EXR0,etA0,1,  clm2,ROW0,  CLMS2,ROWS6,  clmA,row3,  _exit); // RGT 0, back to the house\n"
"\n")])

patch('DialogueWindow_Create.gml', [(
"dm_dialogue[?object_get_name(NPC_D)+'02'+STR_Type] = TYPE_SHOP1;   // Shop Owner\n",
"dm_dialogue[?object_get_name(NPC_D)+'02'+STR_Type] = TYPE_SHOP1;   // Shop Owner\n"
"dm_dialogue[?object_get_name(NPC_D)+'03'+STR_Type] = TYPE_SHOP1;   // ZX: Rare Candy man, YES / NO choice\n")])

patch('init_data_dialogue.gml', [(
"_dk=_DK0D01;\n",
"_dk=_DK0D02; // ZX: Rare Candy man in the dev room\n"
"_dm[?_dk+'A'+_DK_SKIP]= SkipType_TOEND;\n"
"_dm[?_dk+'A']='WANT A<'\n"
"             +'RARE<'\n"
"             +'CANDY?';\n"
"_dm[?_dk+'AA']=_dm[?_dk+'A']; // default\n"
"_dk=_DK0D01;\n")])

patch('NPC_D_init2.gml', [(
"if (val(f.dm_quests[?Paid_DATAKEY])) // if already paid\n",
"if (ver==3)\n{   // ZX: Rare Candy man. Nothing to sell, no locked door.\n    timer     = 0;\n    sub_state = SUB_STATE_IDLE1;\n}\nelse if (val(f.dm_quests[?Paid_DATAKEY])) // if already paid\n")])

patch('NPC_D_update.gml', [(
"\nswitch(sub_state)\n{",
"\nif (ver==3){zx_rare_candy_update(); exit;} // ZX: Rare Candy man\n\nswitch(sub_state)\n{")])

patch('data_spawn.gml', [(
"else if (is_ancestor(_OBJECT,NPC_D)) // NPC_D: Merchant",
"else if (is_ancestor(_OBJECT,NPC_D) && _VERSION!=3) // NPC_D: Merchant. ZX: v3 is not a merchant")])


patch('RoomData_Create.gml', [(
"        RoomData_Create_3(); // get and set data for `g.dm_rm`, `g.dm_spawn`, `g.dm_dungeon`, ...\n",
"        RoomData_Create_3(); // get and set data for `g.dm_rm`, `g.dm_spawn`, `g.dm_dungeon`, ...\n"
"        zx_devroom_data(); // ZX: adds the secret dev room\n")])


patch('GameObjectData_Create.gml', [(
"data_go_scr(  o_name, NPC_init1, NPC_D_init2, NPC_D_update, NPC_D_udp, NPC_draw);\n",
"data_go_scr(  o_name, NPC_init1, NPC_D_init2, NPC_D_update, NPC_D_udp, NPC_draw);\n"
"data_go_prop2(o_name+\"03\", PIb, HBt, CSb,   0,    0,   0, _RSP,    0,    0,    0,    0,    0,    0); // ZX: Rare Candy man\n")])


patch('TitleScreen_Create.gml', [(None,
"\n// ZX: the logo and story text were placed before the camera was centred, which put\n"
"// them off to the left on a narrower picture. Centre them on the scene, like the sword.\n"
"HOME_X = g.rm_w_ - VIEW_W_OG_;\n"
"x = HOME_X;\n")])


patch('PauseMenu_udp.gml', [(
"    drawX -= (canDrawSections-ANIM_FRAMES_DEF)<<4;\n",
"    drawX -= (canDrawSections-ANIM_FRAMES_DEF)<<4;\n"
"    // ZX: on a narrow picture the open map would run off the left edge. Slide the whole window right.\n"
"    if (drawX < viewXL()+4)\n"
"    {\n"
"        zx_map_shift = min((viewXL()+4)-drawX, max(0, (viewXR()-3) - (get_menu_x()+Window_W0)));\n"
"        drawX += zx_map_shift;\n"
"    }\n"),(
"drawX = get_menu_x();\n",
"drawX = get_menu_x();\nzx_map_shift = 0; // ZX: see the map block below\n"),(
"Window_xl0 = get_menu_x();\n",
"Window_xl0 = get_menu_x() + zx_map_shift; // ZX\n")])


# ZX: on Android, OTHER and DEV TOOLS are opened from the Difficulty & Accessibility page and go back to it.
patch('OptionsMenu_Other_update.gml', [(
"        timer = DURATION0;\n        menu_state = menu_state_MAIN;\n",
"        timer = DURATION0;\n        menu_state = zx_menu_back();\n"),(
"        timer = DURATION1;\n        menu_state = menu_state_MAIN;\n    }\n    break;}\n}",
"        timer = DURATION1;\n        menu_state = zx_menu_back();\n    }\n    break;}\n}")])
patch('OptionsMenu_DevTools_update.gml', [(
"        menu_state = menu_state_MAIN;\n",
"        menu_state = zx_menu_back();\n", 'all')])


patch('ZALiA.project.gmx', [(
"    <shader type=\"GLSLES\">shaders\\shd_SaturationBrightness.shader</shader>\n",
"    <shader type=\"GLSLES\">shaders\\shd_SaturationBrightness.shader</shader>\n"
"    <shader type=\"GLSLES\">shaders\\shd_zx_present.shader</shader>\n"),(
"<constant name=\"BASE_GAME_RESOLUTION_W\">480</constant>",
"<constant name=\"BASE_GAME_RESOLUTION_W\">global.zx_base_w</constant>"),(
"        <script>scripts\\OptionsMenu_Other_update.gml</script>\n",
"        <script>scripts\\OptionsMenu_Other_update.gml</script>\n"
"        <script>scripts\\OptionsMenu_Zx_update.gml</script>\n"
"        <script>scripts\\OptionsMenu_Draw_Zx.gml</script>\n"
"        <script>scripts\\zx_apply.gml</script>\n"
"        <script>scripts\\zx_in_preset.gml</script>\n"
"        <script>scripts\\zx_rescue.gml</script>\n"
"        <script>scripts\\zx_calm.gml</script>\n"
"        <script>scripts\\zx_skin_palette.gml</script>\n"
"        <script>scripts\\zx_calc_width.gml</script>\n"
"        <script>scripts\\zx_width_locks.gml</script>\n"
"        <script>scripts\\zx_set_width.gml</script>\n"
"        <script>scripts\\zx_hotkeys_update.gml</script>\n"
"        <script>scripts\\zx_spell_icon.gml</script>\n"
"        <script>scripts\\zx_hotkey_name.gml</script>\n"
"        <script>scripts\\zx_menu_back.gml</script>\n"
"        <script>scripts\\Surface_Post_Draw.gml</script>\n"
"        <script>scripts\\zx_warp.gml</script>\n"
"        <script>scripts\\zx_can_warp.gml</script>\n"
"        <script>scripts\\zx_is_rando.gml</script>\n"
"        <script>scripts\\zx_state_save.gml</script>\n"
"        <script>scripts\\zx_state_load.gml</script>\n"
"        <script>scripts\\zx_state_map.gml</script>\n"
"        <script>scripts\\zx_state_update.gml</script>\n"
"        <script>scripts\\zx_devroom_update.gml</script>\n"
"        <script>scripts\\zx_rare_candy_update.gml</script>\n"
"        <script>scripts\\zx_devroom_data.gml</script>\n"
"        <script>scripts\\zx_map_clone_prefix.gml</script>\n"),
("        <sprite>sprites\\spr_Menu_Heart_icon_1a</sprite>\n",
 "        <sprite>sprites\\spr_Menu_Heart_icon_1a</sprite>\n"
 "        <sprite>sprites\\spr_zx_spell_icons</sprite>\n"
 "        <sprite>sprites\\spr_zx_half_heart</sprite>\n")], root=SRC)
print('done')
