/// zx_hof_load()
// ZX: Hardcore Hall of Fame. Reads it into g.zx_hof, a map kept for the session:
// "started": a Hardcore run has been started once, so the Hall is shown.
// "n": the number of runs, 10 at most, the best one first. For run 0:
// "name0", "skin0", "cry0" crystals placed, "atk0" "mag0" "lif0" levels,
// "done0" times the game was finished, "s0" the score it is ranked by.
// Returns whether the Hall is shown.

ds_map_clear(g.zx_hof);

var _FILE_NAME = "ZALiA_zx_hof.txt";
if (file_exists(_FILE_NAME))
{
    var _FILE = file_text_open_read(_FILE_NAME);
    if (_FILE!=-1)
    {
        var _DATA = file_text_read_string(_FILE);
                    file_text_close(_FILE);
        var _dm = json_decode(_DATA);
        if (_dm!=-1)
        {
            ds_map_copy(g.zx_hof, _dm);
            ds_map_destroy(_dm); _dm=undefined;
        }
    }
}

g.zx_hof_dirty = true; // the colors of the skins have to be made again, see zx_hof_build_pal()

return sign(val(g.zx_hof[?"started"]));
