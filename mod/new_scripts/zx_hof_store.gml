/// zx_hof_store()
// ZX: Hardcore Hall of Fame. Writes g.zx_hof to its file. See zx_hof_load().

var _FILE = file_text_open_write("ZALiA_zx_hof.txt");
if (_FILE!=-1)
{
    file_text_write_string(_FILE, json_encode(g.zx_hof));
    file_text_close(_FILE);
}
