/// zx_pad_set(which, button)
// ZX: Options > Controls picked a button for CONFIRM (0) or CANCEL (1).
// Only the four face buttons can be used. Returns whether it was accepted.

var _WHICH  = argument0;
var _BUTTON = argument1;

if (_BUTTON!=gp_face1 
&&  _BUTTON!=gp_face2 
&&  _BUTTON!=gp_face3 
&&  _BUTTON!=gp_face4 )
{
    return false;
}

var _CONFIRM = zx_pad_btn(0);
var _CANCEL  = zx_pad_btn(1);
if (_WHICH==0)
{
    if (_BUTTON==_CANCEL)  _CANCEL  = _CONFIRM; // they trade places
    _CONFIRM = _BUTTON;
}
else
{
    if (_BUTTON==_CONFIRM) _CONFIRM = _CANCEL;
    _CANCEL  = _BUTTON;
}

// JUMP may be on a shoulder button. Then the other one gets a free face button.
if (_CONFIRM<gp_face1 || _CONFIRM>gp_face4)
{
    if (_CANCEL==gp_face1)  _CONFIRM = gp_face2;
    else                    _CONFIRM = gp_face1;
}
if (_CANCEL<gp_face1 || _CANCEL>gp_face4)
{
    if (_CONFIRM==gp_face2) _CANCEL  = gp_face1;
    else                    _CANCEL  = gp_face2;
}

Input.zx_pad_confirm = _CONFIRM-gp_face1+1;
Input.zx_pad_cancel  = _CANCEL -gp_face1+1;
zx_pad_store();
return true;
