/// zx_pad_store()
// ZX: writes the CONFIRM and CANCEL buttons. See zx_pad_load() for the file.
// The app's side panel reads them too.

var _FILE = file_text_open_write("ZALiA_zx_pad.txt");
if (_FILE==-1) exit;

file_text_write_string(_FILE, Input.zx_pad_first);
file_text_writeln(_FILE);
file_text_write_string(_FILE, string(Input.zx_pad_confirm)+string(Input.zx_pad_cancel));
file_text_close(_FILE);
