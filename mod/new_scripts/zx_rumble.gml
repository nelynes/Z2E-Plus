/// zx_rumble(kind)
// ZX: asks the Android app for a vibration. The app watches this file (ZShot.java)
// and plays it with the strength set in its side panel, or not at all when that is Off.
// kind: 0 sword strike, 1 enemy defeated, 2 Link hurt, 3 boss defeated


if (os_type!=os_android) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

var _FILE = file_text_open_write("ZALiA_rumble.txt");
if (_FILE!=-1)
{
    file_text_write_string(_FILE, string(argument0));
    file_text_close(_FILE);
}
