// The version shown in a file's Properties. Set JOLPAI_FILE and JOLPAI_WHAT before including.
#include <winver.h>
#include "version.h"

VS_VERSION_INFO VERSIONINFO
FILEVERSION VERSION_COMMAS,0
PRODUCTVERSION VERSION_COMMAS,0
FILEOS VOS_NT_WINDOWS32
FILETYPE VFT_APP
BEGIN
    BLOCK "StringFileInfo"
    BEGIN
        BLOCK "040904b0"
        BEGIN
            VALUE "CompanyName", "Md Yeamin Talukder"
            VALUE "FileDescription", JOLPAI_WHAT
            VALUE "FileVersion", VERSION_TEXT
            VALUE "LegalCopyright", "Copyright 2026 Md Yeamin Talukder. Apache License 2.0."
            VALUE "OriginalFilename", JOLPAI_FILE
            VALUE "ProductName", "Jolpai Keyboard"
            VALUE "ProductVersion", VERSION_TEXT
        END
    END
    BLOCK "VarFileInfo"
    BEGIN
        VALUE "Translation", 0x409, 1200
    END
END
