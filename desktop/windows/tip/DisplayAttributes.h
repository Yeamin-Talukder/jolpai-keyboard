#pragma once

#include <msctf.h>

/// How the unfinished word looks: underlined in Avro, plain in Bijoy (as Bijoy types).
// {C7158108-324A-40EC-9728-3C05B1E6DA35}
inline constexpr GUID kUnderlinedWord = {0xc7158108, 0x324a, 0x40ec, {0x97, 0x28, 0x3c, 0x05, 0xb1, 0xe6, 0xda, 0x35}};
// {55B03A97-1D58-4D71-A0B1-F1E5A2A5D787}
inline constexpr GUID kPlainWord = {0x55b03a97, 0x1d58, 0x4d71, {0xa0, 0xb1, 0xf1, 0xe5, 0xa2, 0xa5, 0xd7, 0x87}};

HRESULT createDisplayAttribute(REFGUID guid, ITfDisplayAttributeInfo** info);
HRESULT createDisplayAttributeEnum(IEnumTfDisplayAttributeInfo** all);
