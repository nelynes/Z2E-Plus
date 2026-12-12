/// zx_warp(exit name)
// ZX: leaves the current scene and enters another one at the given exit.
// Same mechanism the game's own room warper uses.

var _ZX_NAME = argument0;

g.exit_leave = Exit_construct(EXIT_NAME_GAME_START); // triggers the room change
with(g.exit_leave)
{
    goToExitName = _ZX_NAME;
    goToExitNum  = str_hex(strR(goToExitName, string_length(goToExitName)-1));
    goToRoom     = get_exit_rm_name(goToExitName);
}
