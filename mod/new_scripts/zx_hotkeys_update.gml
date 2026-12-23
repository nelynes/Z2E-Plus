/// zx_hotkeys_update()
// ZX: hotkey combos and the quick spell button.
// Called at the end of Input_update2a(), in the Input instance.
//
// Hold the hotkey button (g.zx_val[8]) and press:
//   START: close the game      face2 (B): screenshot
//   face4 (Y): performance     face1 (A): screen filter on/off
//   R1: save state    L1: load state    (see zx_state_save())
//   face3 (X): fast-forward on/off
// The keys 1 to 6 (the extra touch buttons) do the same without the hotkey button:
//   1: save state   2: load state   3: screenshot   4: screen filter on/off   5: performance   6: fast-forward
// R1 alone: cast the quick spell, or open the spell menu if none is registered.


if(!instance_exists(g) 
|| !instance_exists(f) )
{
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


var _HK = false;
switch(g.zx_val[8]){
case 0:{_HK = Magic_held;         break;} // SELECT, the Magic button
case 1:{_HK = GP_Shoulder2L_held; break;} // L2
case 2:{_HK = GP_Shoulder2R_held; break;} // R2
case 3:{if (gamepad_slot!=-1) _HK = gamepad_button_check(gamepad_slot, gp_stickl); break;} // L3
case 4:{if (gamepad_slot!=-1) _HK = gamepad_button_check(gamepad_slot, gp_stickr); break;} // R3
}
var _HK_IS_MAGIC = g.zx_val[8]==0;


// When the hotkey is also the Magic button, a spell is cast when 
// the button is released, and only if no combo was used meanwhile.
var _MAGIC_TAP = false;
if (_HK && !zx_hk_held) zx_hk_used = false;
if(!_HK &&  zx_hk_held && _HK_IS_MAGIC && !zx_hk_used) _MAGIC_TAP = true;
zx_hk_held = _HK;
if (_HK_IS_MAGIC) Magic_pressed = E * _MAGIC_TAP;


zx_qs_pressed = false;
var _R1 = GP_Shoulder1R_pressed || keyboard_check_pressed(ord("Q")); // Q: the touch R1 button

var _combo = 0;
if (_HK)
{
         if (GP_Start_pressed || Pause_pressed || keyboard_check_pressed(vk_enter)) _combo = 1;
    else if (GP_Face2_pressed)      _combo = 2;
    else if (GP_Face4_pressed)      _combo = 3;
    else if (GP_Face1_pressed)      _combo = 4;
    else if (_R1)                   _combo = 5;
    else if (GP_Shoulder1L_pressed) _combo = 6;
    else if (GP_Face3_pressed)      _combo = 7;
    
    if (_combo)
    {
        zx_hk_used  = true;
        zx_hk_block = true;
    }
}

// The extra touch buttons send the keys 1 to 6. Each does its hotkey's job with one tap.
if(!_combo)
{
         if (keyboard_check_pressed(ord("1"))) _combo = 5; // save state
    else if (keyboard_check_pressed(ord("2"))) _combo = 6; // load state
    else if (keyboard_check_pressed(ord("3"))) _combo = 2; // screenshot
    else if (keyboard_check_pressed(ord("4"))) _combo = 4; // screen filter on/off
    else if (keyboard_check_pressed(ord("5"))) _combo = 3; // FPS counter
    else if (keyboard_check_pressed(ord("6"))) _combo = 7; // fast-forward on/off
}

if (_combo)
{
    switch(_combo){
    case 1:{ // close the game. The marker file asks the Android shell to close the app as well.
    if (g.zx_hc && g.room_type=="A" && instance_exists(global.pc) && !g.zx_hc_pending) zx_hc_write(1); // Hardcore: closing the game costs nothing, and gains nothing
    var _ZX_F = file_text_open_write("ZALiA_quit.txt");
    if (_ZX_F!=-1){file_text_write_string(_ZX_F,"1"); file_text_close(_ZX_F);}
    game_end();
    break;}
    case 2:{g.zx_shot_request = true; aud_play_sound(get_audio_theme_track(dk_CursorSpellMenu)); break;}
    case 3:{ // FPS counter. Also turns off the game's own tiny performance overlay.
    g.zx_show_fps = !g.zx_show_fps;
    if (g.can_show_debug_overlay){g.can_show_debug_overlay = false; show_debug_overlay(false);}
    aud_play_sound(get_audio_theme_track(dk_CursorSpellMenu));
    break;}
    case 4:{ // the side panel's screen filter on or off, see zx_view_tell()
    g.zx_shaders_off = !g.zx_shaders_off;
    if (g.zx_shaders_off) g.zx_note = "SCREEN FILTER OFF";
    else                  g.zx_note = "SCREEN FILTER ON";
    g.zx_note_t = 120;
    aud_play_sound(get_audio_theme_track(dk_CursorSpellMenu));
    break;}
    case 5:{
         if (g.zx_hc)        g.zx_note = "NO SAVE STATES IN HARDCORE";
    else if (zx_state_save()) g.zx_note = "STATE SAVED";
    else                 g.zx_note = "CANNOT SAVE NOW";
    g.zx_note_t = 120;
    break;}
    case 6:{
         if (g.zx_hc)        g.zx_note = "NO SAVE STATES IN HARDCORE";
    else if (zx_state_load()) g.zx_note = "STATE LOADED";
    else if(!file_exists("ZALiA_zx_state_"+string(f.file_num)+".txt")) g.zx_note = "NO SAVED STATE";
    else                 g.zx_note = "CANNOT LOAD NOW";
    g.zx_note_t = 120;
    break;}
    case 7:{
    g.zx_ff = !g.zx_ff;
    if (g.zx_ff) g.zx_note = "FAST-FORWARD ON";
    else         g.zx_note = "FAST-FORWARD OFF";
    g.zx_note_t = 120;
    break;}
    }
}
if(!_HK 
&&  _R1 
&&  g.gui_state==g.gui_state_NONE 
&&  g.room_type=="A" )
{
    if (g.zx_qs 
    &&  f.spells&g.zx_qs )
    {
        zx_qs_pressed = true;
    }
    else if (f.spells)
    {   // no quick spell yet: open the spell menu, like pressing START
        Pause_pressed = S;
        Pause_held    = S;
    }
}


// Fast-forward: while it is on, the overworld map and dialogue run at double speed.
// Action scenes keep their speed: their timing is built on the normal frame rate.
var _ZX_SPEED = ROOM_SPEED_BASE;
if (g.zx_ff 
&& (g.room_type=="C" || (g.room_type=="A" && g.dialogue_source!=noone)) )
{
    _ZX_SPEED = ROOM_SPEED_BASE<<1;
}
if (room_speed!=_ZX_SPEED) room_speed = _ZX_SPEED;


// After a combo, the buttons used for it do nothing until they are all released.
if (zx_hk_block)
{
    if(!_HK 
    && !GP_Start_held 
    && !GP_Face1_held && !GP_Face2_held && !GP_Face3_held && !GP_Face4_held 
    && !GP_Shoulder1L_held && !GP_Shoulder1R_held 
    && !keyboard_check(vk_enter) )
    {
        zx_hk_block = false;
    }
    else
    {
        Pause_pressed  = 0; Pause_held  = 0; Pause_released  = 0;
        Jump_pressed   = 0; Jump_held   = 0; Jump_released   = 0;
        Attack_pressed = 0; Attack_held = 0; Attack_released = 0;
        Other1_pressed = 0; Other1_held = 0;
        Other2_pressed = 0; Other2_held = 0;
        Other3_pressed = 0; Other3_held = 0;
        Other4_pressed = 0; Other4_held = 0;
    }
}


zx_devroom_update(); // ZX: hidden dev room entrance
zx_state_update();   // ZX: finishes a load state
zx_hc_update();      // ZX: Hardcore mode
if (g.zx_width_pending) zx_set_width(); // ZX: a picture width change that had to wait
