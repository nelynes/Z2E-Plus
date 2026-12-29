/// zx_pad_load()
// ZX: reads the controller buttons picked in the app's setup screen (ZPadSetup.java). Called once, 
// at the end of Input_Create(), in the Input instance.
//
// Buttons are numbers: 1 to 4 for gp_face1 to gp_face4, 0 for not picked.
// "ZALiA_zx_pad.txt" line 1: the setup's CONFIRM, CANCEL, JUMP, ATTACK, such as "2134". Only the setup writes it.
//                    line 2: the CONFIRM and CANCEL in use, such as "21". Options > Controls changes it.
// With no file nothing changes: JUMP confirms and the unused button cancels, as in ZALiA.

zx_pad_first   = "0000";
zx_pad_confirm = 0;
zx_pad_cancel  = 0;
zx_confirm_pressed = false; // see zx_pad_update()
zx_cancel_pressed  = false;

var _FILE_NAME = "ZALiA_zx_pad.txt";
if(!file_exists(_FILE_NAME)) exit;

var _FILE = file_text_open_read(_FILE_NAME);
if (_FILE==-1) exit;

var _LINE1 = file_text_read_string(_FILE);
             file_text_readln(_FILE);
var _LINE2 = file_text_read_string(_FILE);
             file_text_close(_FILE);
_LINE1 = string_digits(_LINE1);
_LINE2 = string_digits(_LINE2);

if (string_length(_LINE1)==4) zx_pad_first = _LINE1;
if (string_length(_LINE2)!=2) _LINE2 = string_copy(zx_pad_first,1,2);

var _CONFIRM = real(string_char_at(_LINE2,1));
var _CANCEL  = real(string_char_at(_LINE2,2));
if (_CONFIRM>=1 && _CONFIRM<=4 
&&  _CANCEL >=1 && _CANCEL <=4 
&&  _CONFIRM!=_CANCEL )
{
    zx_pad_confirm = _CONFIRM;
    zx_pad_cancel  = _CANCEL;
}


// JUMP and ATTACK become the defaults. What was set in Options > Controls for a controller still wins.
var _JUMP   = real(string_char_at(zx_pad_first,3));
var _ATTACK = real(string_char_at(zx_pad_first,4));
if (_JUMP  >=1 && _JUMP  <=4 
&&  _ATTACK>=1 && _ATTACK<=4 
&&  _JUMP!=_ATTACK )
{
    GP_jump_DEFAULT   = gp_face1+_JUMP-1;
    GP_attack_DEFAULT = gp_face1+_ATTACK-1;
    
    // the two buttons left over
    var _i, _n=0;
    for(_i=1; _i<=4; _i++)
    {
        if (_i==_JUMP || _i==_ATTACK) continue;//_i
        if(!_n) GP_other1_DEFAULT = gp_face1+_i-1;
        else    GP_other2_DEFAULT = gp_face1+_i-1;
        _n++;
    }
    
    gamepad_set_default();
}
