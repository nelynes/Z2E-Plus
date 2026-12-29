/// zx_pad_btn(which)
// ZX: the controller button in use for CONFIRM (0) or CANCEL (1).
// Not picked yet: the JUMP button confirms and the first unused button cancels.

if (argument0==0)
{
    if (Input.zx_pad_confirm) return gp_face1+Input.zx_pad_confirm-1;
    return Input.GP_jump;
}

if (Input.zx_pad_cancel) return gp_face1+Input.zx_pad_cancel-1;
return Input.GP_other1;
