/// zx_pad_reset()
// ZX: SET DEFAULTS in Options > Controls. CONFIRM and CANCEL go back to what the app's 
// setup screen picked, or to JUMP and the unused button when it was skipped.

Input.zx_pad_confirm = real(string_char_at(Input.zx_pad_first,1));
Input.zx_pad_cancel  = real(string_char_at(Input.zx_pad_first,2));
if (file_exists("ZALiA_zx_pad.txt")) zx_pad_store();
