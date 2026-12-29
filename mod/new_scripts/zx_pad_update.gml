/// zx_pad_update()
// ZX: CONFIRM and CANCEL for the menus, apart from JUMP and ATTACK.
// Called at the end of Input_update2a(), in the Input instance, after zx_hotkeys_update().

zx_confirm_pressed = Jump_pressed;
zx_cancel_pressed  = Other1_pressed;

if (zx_pad_confirm)
{
    zx_confirm_pressed = keyboard_check_pressed(vk_space); // the touch A button
    zx_cancel_pressed  = false;
    if (gamepad_slot!=-1)
    {
        if (gamepad_button_check_pressed(gamepad_slot, zx_pad_btn(0))) zx_confirm_pressed = true;
        if (gamepad_button_check_pressed(gamepad_slot, zx_pad_btn(1))) zx_cancel_pressed  = true;
    }
    
    if (zx_hk_held || zx_hk_block)
    {   // the button is part of a hotkey combo
        zx_confirm_pressed = false;
        zx_cancel_pressed  = false;
    }
}
