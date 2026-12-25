// The theme showcase on the home page: one keyboard, drawn on a canvas, that types by itself and
// changes between real Jolpai themes. Colours, glows, time-of-day stops, press effects and key
// springs are the app's own (theme-engine: BuiltInThemes, LiveThemes, PressEffects, RubberSpring).
(() => {
  const T = {"light":[{"n":"Living aurora","c":["ff08141a","ff0c1c24","1affffff","3dffffff","0fffffff","ffffffff","ffb5e3d0","ff6bf0b4","ff04291a","1affffff"],"d":1,"g":[["4d3ddc97",0.25,-0.05,0.75],["388b6bff",0.9,0.35,0.55]],"r":14,"p":6,"fx":"TRAIL","ec":"ff9ff7cf","dr":1},{"n":"Nebula drift","c":["ff0e0b1f","ff181233","1fffffff","40ffffff","12ffffff","fff3f0ff","ffc9c0ee","ffb9a4ff","ff22145a","1affffff"],"d":1,"g":[["5c9d7bff",0.15,0.0,0.75],["4d4fa3ff",0.9,1.0,0.65]],"r":14,"p":6,"dr":1},{"n":"Tide drift","c":["ff051a1f","ff072630","1affffff","3dffffff","0fffffff","ffe8fffb","ffa6dcd2","ff4ff0cf","ff00241d","1affffff"],"d":1,"g":[["5232e0c4",0.5,1.15,0.85],["382f7bff",0.05,-0.05,0.55]],"r":14,"p":6,"dr":1},{"n":"Ember drift","c":["ff17100a","ff21160d","1fffffff","40ffffff","12ffffff","fffff4e8","ffe4c6a6","ffffb866","ff3a1f00","1affffff"],"d":1,"g":[["4dff9f43",0.5,1.15,0.85],["26ff6b4a",0.05,-0.05,0.5]],"r":14,"p":6,"dr":1},{"n":"Lavender drift","c":["ff16122a","ff1f1938","1fffffff","40ffffff","12ffffff","ffffffff","ffd4c8f5","ffcbb8ff","ff261655","1affffff"],"d":1,"g":[["4db79cff",0.5,1.1,0.85],["2eff9ce0",0.9,0.0,0.5]],"r":14,"p":6,"dr":1},{"n":"Aurora drift","c":["ff08141a","ff0c1c24","1affffff","3dffffff","0fffffff","ffffffff","ffb5e3d0","ff6bf0b4","ff04291a","1affffff"],"d":1,"g":[["4d3ddc97",0.25,-0.05,0.75],["388b6bff",0.9,0.35,0.55]],"r":14,"p":6,"dr":1}],"keys":[{"n":"Heartbeat","c":["ff1e1018","ff2a1422","ff33202b","ff4a2e3e","ff281820","fffbeaf1","ffd1a3b6","ffff8fb3","ff3d0a1e",0],"d":1,"r":14,"p":6,"fx":"HEARTS","ec":"ffff9ec0"},{"n":"Neon halo","c":["ff04060a",0,"ff0b0f16","ff16202c","ff070a10","ffe6fbff","ff6fd8ee","ff00d9f5","ff00191e","ff0e7c8f"],"d":1,"r":10,"p":6,"fx":"HALO","ec":"ff39e6ff"},{"n":"Raindrop","c":["ff161d24",0,"ff222c36","ff31404d","ff1b242c","ffe6eef4","ff96a8b6","ff8cc8f0","ff0e2a3d",0],"d":1,"r":12,"p":6,"fx":"DROPLET","ec":"ffa8d8ff"},{"n":"Stardust","c":["ff0b1026","ff151b3d","ff1e2651","ff2c3670","ff131939","fff1f3ff","ffa9b2e0","ffffd27a","ff2b1d00",0],"d":1,"r":12,"p":6,"fx":"TRAIL","ec":"ffffe3a3"},{"n":"Teal ink","c":["ff061a1c",0,"ff0f2a2d","ff1a3e42","ff0b2124","ffe2faf7","ff8cc7c0","ff5eead4","ff00291f","ff15403f"],"d":1,"r":10,"p":6,"fx":"INK","ec":"ff5eead4"},{"n":"Neon line","c":["ff07060b",0,"ff100e17","ff1e1a2b","ff0a0910","fff6eeff","ffb79ce8","ffd36bff","ff1e0030","ff3a2a55"],"d":1,"r":10,"p":6,"fx":"UNDERLINE","ec":"ffe08bff"},{"n":"Twinkle","c":["ff0a0f22","ff101833","ff1b2547","ff283460","ff121a33","fff0f2ff","ffa8b0da","ffffe08a","ff2e2400",0],"d":1,"r":12,"p":6,"fx":"SPARKLE","ec":"fffff0b8"},{"n":"Fireflies","c":["ff0b1610","ff102018","ff1c3024","ff284232","ff122019","ffeaf5e6","ff9dbb98","ffe8d36a","ff2a2300",0],"d":1,"r":12,"p":6,"fx":"MOTES","ec":"ffffe680"}],"bounce":[{"n":"Jelly","c":["ffede6fa",0,"ffffffff","ffe2d6f7","ffe4daf6","ff2a2140","ff7c6f98","ff7a5cd6","ffffffff",0],"d":0,"r":20,"p":6,"s":1,"fx":"JELLY","ec":"ffb9a4ff"},{"n":"Blueberry","c":["ff0f1530",0,"ff1e2a52","ff2b3a6e","ff172042","ffeef1ff","ffa3aedd","ff8fa8ff","ff0f1a4a",0],"d":1,"r":20,"p":6,"s":1,"fx":"JELLY","ec":"ffb8c8ff"},{"n":"Gum drop","c":["ff1c1020",0,"ff341e3c","ff4a2c55","ff28162e","fffbefff","ffd2a9dc","fff08bd8","ff3d0a33",0],"d":1,"r":20,"p":6,"s":1,"fx":"RUBBER","ec":"ffffb3ea"},{"n":"Mochi","c":["ffeef2e4",0,"fffdfef8","ffe1e9cf","ffe4ead6","ff23301a","ff6e7e5e","ff5b7f3a","ffffffff",0],"d":0,"r":24,"p":6,"s":1,"fx":"RUBBER","ec":"ffd6e8b8"},{"n":"Lime jelly","c":["ff101a0e",0,"ff1f3119","ff2e4725","ff182714","fff0fbe8","ffa8cc92","ffb6f23a","ff1c2a00",0],"d":1,"r":20,"p":6,"s":1,"fx":"JELLY","ec":"ffd6ff8a"},{"n":"Rubber","c":["ff1a1d22",0,"ff2c3038","ff3a404a","ff23272d","ffedeff3","ff9aa0ab","ff8fb8ff","ff0f2347",0],"d":1,"r":18,"p":6,"s":1,"fx":"RUBBER","ec":"ffffffff"}],"glass":[{"n":"iOS 26 glass","c":["8ddddfe6","ffd6d9e1","faffffff","ffe4e6ec","faffffff","ff000000","ff6e6e73","ff0a84ff","ff000000",0],"d":0,"g":[["66ffe680",0.2,0.0,0.7],["55ffefa0",0.75,0.0,0.7]],"r":9,"p":5,"b":28},{"n":"Glass blush","c":["99f0e7eb","ffe6dbe2","f2ffffff","ffffffff","a6ffffff","ff1c1c1e","ff6b6b70","ffe0306a","ff000000","ccffffff"],"d":0,"g":[["88ffb3c8",0.2,0.0,0.9],["66ffd0b0",0.85,0.1,0.8]],"r":12,"p":5,"s":1,"gl":1,"b":28},{"n":"Glass sky","c":["95e6edf6","ffd9e3f0","f2ffffff","ffffffff","a6ffffff","ff1c1c1e","ff6b6b70","ff0a84ff","ff000000","ccffffff"],"d":0,"g":[["8890c8ff",0.1,0.0,0.9],["66b8e0ff",0.9,0.15,0.8]],"r":12,"p":5,"s":1,"gl":1,"b":28},{"n":"Glass lilac","c":["99ebe7f3","ffdfdaec","f2ffffff","ffffffff","a6ffffff","ff1c1c1e","ff6b6b70","ff6a4fe0","ffffffff","ccffffff"],"d":0,"g":[["88c0a8ff",0.1,0.0,0.9],["66ffb8e8",0.9,0.1,0.8]],"r":12,"p":5,"s":1,"gl":1,"b":28},{"n":"Sapphire glass","c":["b00a1a4f","ff10287a","661a3a8c","992a52b5","40132d6e","ffeaf0ff","ffd1dcf7","ff5cc8ff","ff001e33",0],"d":1,"g":[["305cc8ff",0.15,0.0,0.85],["225cc8ff",0.9,1.0,0.85]],"r":12,"p":6,"gl":1,"b":28},{"n":"Grape glass","c":["b02d0f4a","ff4a1673","664b2470","996a3796","403b1a5b","fff6edff","ffe5d5f7","ffffc94d","ff3a2000",0],"d":1,"g":[["30ffc94d",0.15,0.0,0.85],["22ffc94d",0.9,1.0,0.85]],"r":14,"p":6,"gl":1,"b":28},{"n":"Emerald glass","c":["a804342a","ff04342a","660b5244","9914705e","40074437","ffe6fff7","ffcbf2e7","ff2ee6a8","ff00281c",0],"d":1,"g":[["302ee6a8",0.15,0.0,0.85],["222ee6a8",0.9,1.0,0.85]],"r":12,"p":6,"gl":1,"b":28},{"n":"Sakura glass","c":["aafce4ec","fff6cfdc","e6ffffff","fff5c6d6","99f7d3df","ff3d1f2b","ff9c6b7d","ffc93d67","ffffffff",0],"d":0,"g":[["4dc93d67",0.15,0.0,0.85],["38c93d67",0.9,1.0,0.85]],"r":14,"p":6,"s":1,"gl":1,"b":28}],"time":[{"n":"Day & night","c":["ff0e1525","ff121b30","ff1c2639","ff2c3b58","ff151d2f","ffe6ecf7","ff8c99b3","ff7aa2f7","ff0e1525",0],"d":1,"r":14,"p":6,"t":[{"m":0,"c":["ff0e1525","ff121b30","ff1c2639","ff2c3b58","ff151d2f","ffe6ecf7","ff8c99b3","ff7aa2f7","ff0e1525",0],"d":1},{"m":330,"c":["ff231d3a","ff3d2a4a","ff342b4f","ff4a3e6b","ff2b2443","fff3ecfa","ffbfafd6","fff5b3c8","ff3b1426",0],"d":1},{"m":480,"c":["fffdeee4","ffe6eefa","ffffffff","fff2dccf","fff0e1d8","ff2b2230","ff8c7a85","ffc4532f","ffffffff",0],"d":0},{"m":750,"c":["ffe3f2fd","ffd3e6fa","ffffffff","ffc5ddf5","ffcfe3f7","ff13263a","ff5f7a94","ff2f6fb5","ffffffff",0],"d":0},{"m":990,"c":["fffff1dc","fff9dfc4","fffffcf6","fff4ddba","fff3e0c6","ff33261a","ff8f7458","ffad5a16","ffffffff",0],"d":0},{"m":1110,"c":["ff261a36","ff452645","ff3a2a4d","ff533d69","ff2f2340","fff8ecf4","ffc9a9c9","ffffb58a","ff3a1a08",0],"d":1},{"m":1260,"c":["ff0e1525","ff121b30","ff1c2639","ff2c3b58","ff151d2f","ffe6ecf7","ff8c99b3","ff7aa2f7","ff0e1525",0],"d":1}]},{"n":"Twilight cycle","c":["ff1a1f33",0,"ff272e4a","ff37406a","ff20263e","ffe8ebfa","ff9ca3c9","ff9db0ff","ff141e52",0],"d":1,"r":14,"p":6,"t":[{"m":240,"c":["ff0a0f1f","ff0e1428","ff161e35","ff232e4e","ff10172a","ffe2e8f6","ff8390b0","ff7e9ce8","ff0a1530",0],"d":1},{"m":360,"c":["ff1e2230","ff2e2536","ff2b2f42","ff3d4259","ff242838","fff1edf5","ffb5abc4","fff7b8a8","ff3d1a10",0],"d":1},{"m":480,"c":["ff1a1f33",0,"ff272e4a","ff37406a","ff20263e","ffe8ebfa","ff9ca3c9","ff9db0ff","ff141e52",0],"d":1},{"m":960,"c":["ff1a1f33",0,"ff272e4a","ff37406a","ff20263e","ffe8ebfa","ff9ca3c9","ff9db0ff","ff141e52",0],"d":1},{"m":1110,"c":["ff2a1a35","ff3a1f45","ff3a2849","ff523a66","ff31213e","fff8eafa","ffcda8d6","fff3a0e0","ff3d0e33",0],"d":1},{"m":1320,"c":["ff0a0f1f","ff0e1428","ff161e35","ff232e4e","ff10172a","ffe2e8f6","ff8390b0","ff7e9ce8","ff0a1530",0],"d":1}]},{"n":"Night shift","c":["ff1d232b",0,"ff2b333d","ff3d4753","ff242b34","ffe6ebf0","ff97a3b0","ff8ec0e8","ff0f2638",0],"d":1,"r":12,"p":6,"t":[{"m":300,"c":["ff1c1612",0,"ff2c231c","ff40342a","ff241d17","fff0e2cf","ffb09a80","ffe6a867","ff2e1a05",0],"d":1},{"m":390,"c":["ff1c2226",0,"ff2a3237","ff3b464c","ff232a2e","ffe8eeee","ff9aa8aa","ff9dcfc8","ff10302c",0],"d":1},{"m":480,"c":["ff1d232b",0,"ff2b333d","ff3d4753","ff242b34","ffe6ebf0","ff97a3b0","ff8ec0e8","ff0f2638",0],"d":1},{"m":1020,"c":["ff1d232b",0,"ff2b333d","ff3d4753","ff242b34","ffe6ebf0","ff97a3b0","ff8ec0e8","ff0f2638",0],"d":1},{"m":1200,"c":["ff221f2c",0,"ff312c3e","ff453e56","ff292535","ffede6f2","ffa89db8","ffc7a6e8","ff2a1640",0],"d":1},{"m":1350,"c":["ff1c1612",0,"ff2c231c","ff40342a","ff241d17","fff0e2cf","ffb09a80","ffe6a867","ff2e1a05",0],"d":1}]}],"dark":[{"n":"Olive night","c":["ff1b1e16",0,"ff2b3024","ff3e4534","ff23271d","ffeef0e4","ffa5ad8e","ffb5c94a","ff1f2608",0],"d":1,"r":12,"p":6},{"n":"Emerald","c":["ff04342a",0,"ff0b5244","ff14705e","ff074437","ffe6fff7","ff88d9c0","ff2ee6a8","ff00281c",0],"d":1,"r":12,"p":6},{"n":"Sapphire","c":["ff0a1a4f","ff10287a","ff1a3a8c","ff2a52b5","ff132d6e","ffeaf0ff","ffa3b8f0","ff5cc8ff","ff001e33",0],"d":1,"r":12,"p":6},{"n":"Graphite","c":["ff1c1d1f",0,"ff2e3033","ff46494d","ff252629","ffececec","ff9a9da2","ffff9f43","ff2b1600",0],"d":1,"r":10,"p":6},{"n":"Ruby","c":["ff3a0812",0,"ff5c1222","ff7d1d31","ff4a0d19","ffffecef","fff0a3b1","ffff5a79","ff3a0010",0],"d":1,"r":12,"p":6},{"n":"Midnight","c":["ff0e1525",0,"ff1c2639","ff2c3b58","ff151d2f","ffe6ecf7","ff8c99b3","ff7aa2f7","ff0e1525",0],"d":1,"r":10,"p":6},{"n":"Mocha","c":["ff221a16",0,"ff3a2d26","ff564236","ff2d231e","fff3e7dc","ffb59c88","ffe0a872","ff2a1b10",0],"d":1,"r":10,"p":6},{"n":"Arctic night","c":["ff182327",0,"ff24343a","ff33484f","ff1e2b30","ffe2f1f3","ff93b2b8","ff8fd9d9","ff0d2e30",0],"d":1,"r":12,"p":6}],"pale":[{"n":"Sakura","c":["fffce4ec","fff6cfdc","ffffffff","fff5c6d6","fff7d3df","ff3d1f2b","ff9c6b7d","ffc93d67","ffffffff",0],"d":0,"r":14,"p":6,"s":1},{"n":"Paper","c":["fff3eee4",0,"fffffdf8","ffe6ddcc","ffe7decf","ff2e2a24","ff8a7f70","ff8d5a2b","ffffffff",0],"d":0,"r":8,"p":6,"s":1},{"n":"Sky","c":["ffe3f2fd","ffd3e6fa","ffffffff","ffc5ddf5","ffcfe3f7","ff13263a","ff5f7a94","ff2f6fb5","ffffffff",0],"d":0,"r":14,"p":6,"s":1},{"n":"Lavender","c":["ffede7f6",0,"ffffffff","ffd9ccf0","ffdcd0f2","ff2a2140","ff7c6f98","ff6750a4","ffffffff",0],"d":0,"r":12,"p":6,"s":1},{"n":"Mint","c":["ffe3f4ec",0,"ffffffff","ffc6e8d7","ffcbe8d9","ff143326","ff5d7f70","ff1b7f5a","ffffffff",0],"d":0,"r":12,"p":6,"s":1},{"n":"Honey","c":["fffff1cf","fffbe2a8","fffffcf2","fff7de9a","fff8e3ae","ff3a2c0e","ff94783a","ff9a6200","ffffffff",0],"d":0,"r":14,"p":6,"s":1},{"n":"Cotton candy","c":["ffffc6e5","ffb9d9ff","ccffffff","ffffffff","66ffffff","ff2a1a3a","ff7a5c93","ff8e44d9","ffffffff",0],"d":0,"r":18,"p":6},{"n":"Lagoon","c":["ffd8f3f1","ffbfe6ee","fff7fdfd","ffc2e8e4","ffcdebea","ff0f3036","ff4e7c80","ff117c7c","ffffffff",0],"d":0,"r":14,"p":6,"s":1}],"fest":[{"n":"পহেলা বৈশাখ","c":["fffff6ee","ffffe3d8","ffffffff","fff8cfc6","fff7d8ce","ff3a0f0a","ffa8473b","ffd7261e","ffffffff",0],"d":0,"r":12,"p":6,"s":1},{"n":"ঈদ মোবারক","c":["ff0b3d2e","ff145a43","ff216d53","ff318467","ff123f31","fff7f0da","ffd9bc63","ffd4af37","ff1f1600",0],"d":1,"r":12,"p":6},{"n":"বিজয় দিবস","c":["ff006a4e","ff00553f","ff0f7b5d","ff1b9572","ff005a42","ffffffff","ffcdebdc","ffe2273c","ffffffff",0],"d":1,"r":12,"p":6},{"n":"রমজান","c":["ff0e1630","ff1b2754","ff27356a","ff344684","ff151f43","fff5efdd","ffcdb66e","ffe3c565","ff1c1500",0],"d":1,"r":12,"p":6},{"n":"একুশে ফেব্রুয়ারি","c":["ff121212","ff1f1f1f","ff2f2f2f","ff414141","ff1b1b1b","fff3f3f3","ffbdbdbd","ffc62828","ffffffff",0],"d":1,"r":10,"p":6}]};
  const ICON = {"shift":"M320-160v-280H204q-26 0-36.5-22.5T173-505l276-337q12-15 31-15t31 15l276 337q16 20 5.5 42.5T756-440H640v280q0 17-11.5 28.5T600-120H360q-17 0-28.5-11.5T320-160Zm80-40h160v-320h111L480-754 289-520h111v320Zm80-320Z","backspace":"m560-424 76 76q11 11 28 11t28-11q11-11 11-28t-11-28l-76-76 76-76q11-11 11-28t-11-28q-11-11-28-11t-28 11l-76 76-76-76q-11-11-28-11t-28 11q-11 11-11 28t11 28l76 76-76 76q-11 11-11 28t11 28q11 11 28 11t28-11l76-76ZM360-160q-19 0-36-8.5T296-192L116-432q-16-21-16-48t16-48l180-240q11-15 28-23.5t36-8.5h440q33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H360Zm0-80h440v-480H360L180-480l180 240Zm130-240Z","mood":"M620-520q25 0 42.5-17.5T680-580q0-25-17.5-42.5T620-640q-25 0-42.5 17.5T560-580q0 25 17.5 42.5T620-520Zm-280 0q25 0 42.5-17.5T400-580q0-25-17.5-42.5T340-640q-25 0-42.5 17.5T280-580q0 25 17.5 42.5T340-520Zm-16 408.5Q251-143 197-197t-85.5-127Q80-397 80-480t31.5-156Q143-709 197-763t127-85.5Q397-880 480-880t156 31.5Q709-817 763-763t85.5 127Q880-563 880-480t-31.5 156Q817-251 763-197t-127 85.5Q563-80 480-80t-156-31.5ZM480-480Zm227 227q93-93 93-227t-93-227q-93-93-227-93t-227 93q-93 93-93 227t93 227q93 93 227 93t227-93Zm-227-7q58 0 107-28t79-76q6-12-1-24t-21-12H316q-14 0-21 12t-1 24q30 48 79.5 76T480-260Z","keyboard_return":"m272-440 116 116q11 11 11 28t-11 28q-11 11-28 11t-28-11L148-452q-6-6-8.5-13t-2.5-15q0-8 2.5-15t8.5-13l184-184q11-11 28-11t28 11q11 11 11 28t-11 28L272-520h488v-120q0-17 11.5-28.5T800-680q17 0 28.5 11.5T840-640v120q0 33-23.5 56.5T760-440H272Z","grid_view":"M200-520q-33 0-56.5-23.5T120-600v-160q0-33 23.5-56.5T200-840h160q33 0 56.5 23.5T440-760v160q0 33-23.5 56.5T360-520H200Zm0 400q-33 0-56.5-23.5T120-200v-160q0-33 23.5-56.5T200-440h160q33 0 56.5 23.5T440-360v160q0 33-23.5 56.5T360-120H200Zm400-400q-33 0-56.5-23.5T520-600v-160q0-33 23.5-56.5T600-840h160q33 0 56.5 23.5T840-760v160q0 33-23.5 56.5T760-520H600Zm0 400q-33 0-56.5-23.5T520-200v-160q0-33 23.5-56.5T600-440h160q33 0 56.5 23.5T840-360v160q0 33-23.5 56.5T760-120H600ZM200-600h160v-160H200v160Zm400 0h160v-160H600v160Zm0 400h160v-160H600v160Zm-400 0h160v-160H200v160Zm400-400Zm0 240Zm-240 0Zm0-240Z","language":"M325-111.5q-73-31.5-127.5-86t-86-127.5Q80-398 80-480.5t31.5-155q31.5-72.5 86-127t127.5-86Q398-880 480.5-880t155 31.5q72.5 31.5 127 86t86 127Q880-563 880-480.5T848.5-325q-31.5 73-86 127.5t-127 86Q563-80 480.5-80T325-111.5ZM480-162q26-36 45-75t31-83H404q12 44 31 83t45 75Zm-104-16q-18-33-31.5-68.5T322-320H204q29 50 72.5 87t99.5 55Zm208 0q56-18 99.5-55t72.5-87H638q-9 38-22.5 73.5T584-178ZM170-400h136q-3-20-4.5-39.5T300-480q0-21 1.5-40.5T306-560H170q-5 20-7.5 39.5T160-480q0 21 2.5 40.5T170-400Zm216 0h188q3-20 4.5-39.5T580-480q0-21-1.5-40.5T574-560H386q-3 20-4.5 39.5T380-480q0 21 1.5 40.5T386-400Zm268 0h136q5-20 7.5-39.5T800-480q0-21-2.5-40.5T790-560H654q3 20 4.5 39.5T660-480q0 21-1.5 40.5T654-400Zm-16-240h118q-29-50-72.5-87T584-782q18 33 31.5 68.5T638-640Zm-234 0h152q-12-44-31-83t-45-75q-26 36-45 75t-31 83Zm-200 0h118q9-38 22.5-73.5T376-782q-56 18-99.5 55T204-640Z"};
  const root = document.getElementById('themeShow');
  if (!root) return;
  const $ = s => root.querySelector(s);
  const cv = $('canvas'), ctx = cv.getContext('2d'), phone = $('.ts-phone'), field = $('.ts-text');
  const nameEl = $('.ts-name'), lineEl = $('.ts-line'), rail = $('.ts-rail'), playBtn = $('.ts-play');
  const tabs = [...root.querySelectorAll('[data-fam]')], timeBox = $('.ts-time'), slider = $('.ts-time input'), clock = $('.ts-time output');
  const sky = $('.ts-sky'), fest = $('.ts-fest');
  const still = matchMedia('(prefers-reduced-motion: reduce)').matches;

  const LINES = {
    light: 'Soft lights drift slowly behind the keys while you type.',
    glass: 'Frosted glass: the app behind shows through, blurred.',
    dark: 'Deep, low-glare colours for typing at night.',
    pale: 'Soft light colours that stay easy to read.',
  };
  const FX = {
    HEARTS: 'A small heart floats up from every key.', HALO: 'A thin ring of light lifts off the key.', DROPLET: 'Two rings spread from your fingertip, like a drop on water.',
    TRAIL: 'A trail of light joins each key to the last one.', INK: 'Colour spreads across the key like ink.', UNDERLINE: 'A glowing line grows under the key.',
    SPARKLE: 'Three little stars twinkle at the key’s edges.', MOTES: 'Glowing motes rise from the key like fireflies.',
    JELLY: 'Jelly keys: a deep squash and a slow, wobbly return.', RUBBER: 'Rubber keys: a firm press and a bouncy release.', SQUISH: 'Soft keys with one gentle bounce.',
  };
  const SAY = {
    'Living aurora': 'Northern lights drift behind the keys, with a trail of light as you type.',
    'Day & night': 'Light in the day, dark after sunset. Drag the clock to see it change.',
    'Twilight cycle': 'Rose at dawn, indigo by day, magenta in the evening, navy at night.',
    'Night shift': 'Always dark, and warmer late in the evening.',
  };
  const FEST = {
    'পহেলা বৈশাখ': ['১৪ এপ্রিল', 'The red and white of the new year.', 'nb'], 'ঈদ মোবারক': ['ঈদুল ফিতর ও ঈদুল আযহা', 'Deep green and gold.', 'eid'],
    'বিজয় দিবস': ['১৬ ডিসেম্বর', 'The green and red of the flag.', 'bij'], 'রমজান': ['রমজান মাস', 'Night blue and lantern gold.', 'rom'],
    'একুশে ফেব্রুয়ারি': ['২১ ফেব্রুয়ারি', 'Quiet charcoal with the red of the Shaheed Minar.', 'eku'],
  };
  // What each Avro key press makes: [keys, the Bangla after each key, two other suggestions].
  const W = {
    ami: ['ami', 'আ আম আমি', 'আমই'], tomake: ['tomake', 'ত ত তম তমা তোমাক তোমাকে', 'তোমাকেই'], valobashi: ['valobashi', 'ভ ভা ভাল ভাল ভালব ভালবা ভালবাস ভালবাশ ভালোবাসি', 'ভালবাসি'],
    valo: ['valo', 'ভ ভা ভাল ভালো', 'ভাল'], achi: ['achi', 'আ আচ আচ আছি', 'আছে'], banglay: ['banglay', 'ব বা বান বাং বাংল বাংলা বাংলায়', 'বাংলার'], likhi: ['likhi', 'ল লি লিক লিখ লিখি', 'লেখি'],
    shuvo: ['shuvo', 'স শ শু শুভ শুভ', 'শুভ্র'], noboborsho: ['noboborsho', 'ন ন নব নব নবব নবব নববর নববরস নববরশ নববর্ষ', 'নববর্ষে'],
    eid: ['eid', 'এ এই ঈদ', 'ইদ'], mubarak: ['mubarak', 'ম মু মুব মুবা মুবার মুবারা মোবারক', 'মুবারক'], bijoy: ['bijoy', 'ব বি বিজ বিজ বিজয়', 'বিজয়ী'], dibos: ['dibos', 'দ দি দিব দিব দিবস', 'দিবসে'],
    romjan: ['romjan', 'র র রম রমজ রমজা রমজান', 'রমযান'], omor: ['omor', 'অ অম অম অমর', 'ওমর'], ekushe: ['ekushe', 'এ এক একু একুস একুশ একুশে', 'একুশের'],
  };
  const TALK = [['ami', 'tomake', 'valobashi'], ['ami', 'banglay', 'likhi'], ['ami', 'valo', 'achi']];
  const FTALK = { nb: ['shuvo', 'noboborsho'], eid: ['eid', 'mubarak'], bij: ['bijoy', 'dibos'], rom: ['romjan', 'mubarak'], eku: ['omor', 'ekushe'] };

  // ---- colour
  const px = h => h ? [parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16), parseInt(h.slice(6, 8), 16), parseInt(h.slice(0, 2), 16) / 255] : null;
  const css = (c, a = 1) => `rgba(${c[0] | 0},${c[1] | 0},${c[2] | 0},${(c[3] * a).toFixed(3)})`;
  const mix = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);
  const look = o => ({ c: o.c.map(px), d: o.d, g: (o.g || []).map(g => [px(g[0]), g[1], g[2], g[3]]) });
  Object.values(T).flat().forEach(t => { t.look = look(t); if (t.t) t.t = t.t.map(s => ({ m: s.m, look: look(s) })); });
  const smooth = t => t * t * (3 - 2 * t);
  // LiveThemes.lookAt: blend between the clock's stops; light and dark switch half-way instead.
  function lookAt(stops, min) {
    const s = [...stops].sort((a, b) => a.m - b.m);
    const p = s.filter(x => x.m <= min).pop() || s[s.length - 1], n = s.find(x => x.m > min) || s[0];
    if (p === n) return p.look;
    const span = (n.m - p.m + 1440) % 1440, t = smooth(((min - p.m + 1440) % 1440) / span), a = p.look, b = n.look;
    if (a.d !== b.d) return t < .5 ? a : b;
    const alt = i => i === 1 ? [a.c[0], b.c[0]] : [[...b.c[9] || [0, 0, 0]].slice(0, 3).concat(0), [...a.c[9] || [0, 0, 0]].slice(0, 3).concat(0)];
    return { d: a.d, g: t < .5 ? a.g : b.g, c: a.c.map((x, i) => !x && !b.c[i] ? null : mix(x || alt(i)[0], b.c[i] || alt(i)[1], t)) };
  }

  // ---- the keyboard, in dp
  const KW = 412, TOP = 44, CELL = 51, KH = TOP + CELL * 4 + 8, U = (KW - 8) / 10;
  const KEYS = [];
  const add = (id, label, x, row, w, kind, hint) => KEYS.push({ id, label, x: 4 + x * U, y: TOP + row * CELL, w: w * U, kind, hint, pos: 0, vel: 0, down: 0 });
  [...'qwertyuiop'].forEach((l, i) => add(l, l, i, 0, 1, 0, '1234567890'[i]));
  [...'asdfghjkl'].forEach((l, i) => add(l, l, i + .5, 1, 1, 0));
  add('shift', '@shift', 0, 2, 1.5, 1); [...'zxcvbnm'].forEach((l, i) => add(l, l, i + 1.5, 2, 1, 0)); add('back', '@backspace', 8.5, 2, 1.5, 1);
  add('num', '?123', 0, 3, 1.5, 1); add('mood', '@mood', 1.5, 3, 1, 1); add(',', ',', 2.5, 3, 1, 1); add(' ', 'অভ্র', 3.5, 3, 4, 0); add('.', '.', 7.5, 3, 1, 1); add('enter', '@keyboard_return', 8.5, 3, 1.5, 2);
  const byId = Object.fromEntries(KEYS.map(k => [k.id, k]));
  const ICONS = Object.fromEntries(Object.entries(ICON).map(([k, d]) => [k, new Path2D(d)]));
  const rectOf = (k, t) => ({ x: k.x + t.p / 2, y: k.y + 4, w: k.w - t.p, h: CELL - 8 });
  function icon(c, n, x, y, size, color) {
    c.save(); c.translate(x - size / 2, y - size / 2); c.scale(size / 960, size / 960); c.translate(0, 960); c.fillStyle = color; c.fill(ICONS[n]); c.restore();
  }
  const rr = (c, x, y, w, h, r) => { c.beginPath(); c.roundRect(x, y, w, h, Math.max(0, Math.min(r, h / 2, w / 2))); };
  const SPRING = { RUBBER: [.07, .14, 1400, 41, 420, 12], SQUISH: [.05, .10, 1200, 45, 380, 18], JELLY: [.09, .18, 1100, 30, 260, 8] };
  let strip = ['', '', ''];

  // Panel, glows, top bar and keys of one theme. phase: 0–1, where drifting glows are in their loop.
  function paint(c, t, L, phase, sketch) {
    const [bg, bg2, key, prs, fn, text, hint, acc, onAcc, border] = L.c;
    c.clearRect(0, 0, KW, KH);
    const g = c.createLinearGradient(0, 0, 0, KH); g.addColorStop(0, css(bg)); g.addColorStop(1, css(bg2 || bg));
    c.fillStyle = g; c.fillRect(0, 0, KW, KH);
    L.g.forEach((w, i) => {
      let [col, x, y, r] = w, a = 1;
      if (t.dr) { // LiveThemes.drift: a figure of eight round its place, dimming at the far point
        const p = 2 * Math.PI * ((phase + i * .37) % 1);
        a = 1 - .25 * (1 - Math.cos(p)) / 2; x += .22 * Math.sin(p); y += .14 * Math.sin(2 * p);
      }
      x *= KW; y *= KH; r *= KW;
      const q = c.createRadialGradient(x, y, 0, x, y, r); q.addColorStop(0, css(col, a)); q.addColorStop(1, css(col, 0));
      c.fillStyle = q; c.fillRect(0, 0, KW, KH);
    });
    c.textAlign = 'center'; c.textBaseline = 'middle';
    if (!sketch) {
      icon(c, 'grid_view', 24, 23, 19, css(hint)); icon(c, 'language', KW - 24, 23, 18, css(hint));
      strip.forEach((s, i) => { c.fillStyle = css(text, i === 1 ? 1 : .72); c.font = `${i === 1 ? 600 : 400} 17px "Hind Siliguri", sans-serif`; c.fillText(s, KW / 2 + (i - 1) * 104, 24, 100); });
    }
    const sp = SPRING[t.fx];
    for (const k of KEYS) {
      const r = rectOf(k, t), kind = k.kind, base = kind === 2 ? acc : kind ? fn : key, s = sketch ? 0 : k.pos;
      if (sp && s) { const nw = r.w * (1 + sp[0] * s), nh = r.h * (1 - sp[1] * s); r.x -= (nw - r.w) / 2; r.y += r.h - nh; r.w = nw; r.h = nh; }
      const amt = Math.max(0, Math.min(1, s));
      if (t.s && kind !== 2 && amt < .9) { rr(c, r.x, r.y + 1.5 * (1 - amt), r.w, r.h, t.r); c.fillStyle = L.d ? 'rgba(0,0,0,.4)' : 'rgba(0,0,0,.2)'; c.fill(); }
      rr(c, r.x, r.y, r.w, r.h, t.r);
      c.fillStyle = css(kind === 2 || !amt ? base : mix(base, prs, amt)); c.fill();
      if (kind === 2) { if (amt) { c.fillStyle = `rgba(0,0,0,${.2 * amt})`; c.fill(); } }
      else if (t.gl) {
        const sh = c.createLinearGradient(0, r.y, 0, r.y + r.h); sh.addColorStop(0, 'rgba(255,255,255,.4)'); sh.addColorStop(.35, 'rgba(255,255,255,.1)'); sh.addColorStop(.6, 'rgba(255,255,255,0)'); sh.addColorStop(1, 'rgba(0,0,0,.08)');
        const rim = c.createLinearGradient(0, r.y, 0, r.y + r.h); rim.addColorStop(0, 'rgba(255,255,255,.9)'); rim.addColorStop(.5, 'rgba(255,255,255,.4)'); rim.addColorStop(1, 'rgba(255,255,255,.2)');
        c.fillStyle = sh; c.fill(); c.strokeStyle = rim; c.lineWidth = 1; c.stroke();
      } else if (border) { c.strokeStyle = css(border); c.lineWidth = 1; c.stroke(); }
      if (sketch) continue;
      const mx = r.x + r.w / 2, my = r.y + r.h / 2, col = css(kind === 2 ? onAcc : text);
      if (k.label[0] === '@') icon(c, k.label.slice(1), mx, my, 21, col);
      else { c.fillStyle = k.id === ' ' ? css(hint) : col; c.font = `400 ${k.id === ' ' ? 13.5 : k.id === 'num' ? 15 : 21}px "Hind Siliguri", sans-serif`; c.fillText(k.label, mx, my + 1); }
      if (k.hint) { c.fillStyle = css(hint); c.font = '400 10px "Hind Siliguri", sans-serif'; c.fillText(k.hint, r.x + r.w - 7, r.y + 9); }
    }
  }

  // ---- press effects (PressEffects.frame + KeyEffectsView)
  const DUR = { INK: 380, HALO: 360, TRAIL: 460, MOTES: 640, SPARKLE: 560, DROPLET: 520, HEARTS: 600, UNDERLINE: 380, RUBBER: 360, SQUISH: 360, JELLY: 360 };
  const eo = t => 1 - (1 - t) ** 3;
  const rnd = (seed, i) => { const v = Math.sin(seed * 127.1 + i * 311.7) * 43758.5453; return v - Math.floor(v); };
  let shots = [], seed = 0, lastShot = null;
  function effect(c, p, t) {
    const { r, col, fx, tx, ty } = p, cx = r.x + r.w / 2, cy = r.y + r.h / 2, max = Math.max(r.w, r.h);
    const rgba = a => css(col, Math.max(0, Math.min(1, a)));
    const glow = (x, y, rad, a) => { const g = c.createRadialGradient(x, y, 0, x, y, rad); g.addColorStop(0, rgba(a)); g.addColorStop(1, rgba(0)); c.fillStyle = g; c.fillRect(x - rad, y - rad, 2 * rad, 2 * rad); };
    const inKey = f => { c.save(); rr(c, r.x, r.y, r.w, r.h, p.rad); c.clip(); f(); c.restore(); };
    const line = (x1, y1, x2, y2, w, a) => { c.lineCap = 'round'; c.strokeStyle = rgba(a); c.lineWidth = Math.max(1, w); c.beginPath(); c.moveTo(x1, y1); c.lineTo(x2, y2); c.stroke(); };
    const far = Math.hypot(Math.max(tx - r.x, r.x + r.w - tx), Math.max(ty - r.y, r.y + r.h - ty));
    if (fx === 'INK') inKey(() => { c.fillStyle = rgba(.34 * (t < .55 ? 1 : (1 - t) / .45)); c.beginPath(); c.arc(tx, ty, far * (.15 + .85 * eo(Math.min(1, t / .6))), 0, 7); c.fill(); });
    else if (fx === 'HALO') { const l = r.h * .16 * eo(t); rr(c, r.x - l, r.y - l, r.w + 2 * l, r.h + 2 * l, p.rad + l); c.strokeStyle = rgba(.65 * (1 - t) ** 1.5); c.lineWidth = Math.max(1, r.h * .045 * (1 - .5 * t)); c.stroke(); }
    else if (fx === 'TRAIL') { if (p.from) line(p.from[0], p.from[1], cx, cy, r.h * .13 * (1 - .4 * t), .3 * (1 - t) ** 1.6); glow(cx, cy, max * .55, .42 * (1 - t) ** 2); }
    else if (fx === 'MOTES') for (let i = 0; i < (rnd(p.seed, 3) < .5 ? 1 : 2); i++) {
      const l = Math.min(1, (t - .12 * i) / (1 - .12 * i)); if (l <= 0) continue;
      const x = cx + r.w * (.45 * (rnd(p.seed, i) - .5) + .12 * Math.sin(2 * Math.PI * (l * .7 + rnd(p.seed, i + 5)))), y = cy - r.h * (.1 + 1.1 * eo(l)), a = Math.min(1, l / .1) * (1 - l);
      glow(x, y, r.h * .26, .55 * a); c.fillStyle = rgba(.9 * a); c.beginPath(); c.arc(x, y, r.h * .045, 0, 7); c.fill();
    }
    else if (fx === 'SPARKLE') for (let i = 0; i < 3; i++) {
      const l = (t - .14 * i) / (1 - .14 * i); if (l <= 0) continue;
      const x = cx + ((p.seed + i) % 2 ? 1 : -1) * r.w * (.35 + .2 * rnd(p.seed, i)), y = cy + r.h * .45 * (rnd(p.seed, i + 11) * 2 - 1), s = r.h * .13 * (.3 + .7 * Math.sin(Math.PI * l));
      c.fillStyle = rgba(Math.min(1, l / .08) * (1 - l)); c.beginPath(); c.moveTo(x, y - s); c.quadraticCurveTo(x, y, x + s, y); c.quadraticCurveTo(x, y, x, y + s); c.quadraticCurveTo(x, y, x - s, y); c.quadraticCurveTo(x, y, x, y - s); c.fill();
    }
    else if (fx === 'DROPLET') inKey(() => { for (let i = 0; i < 2; i++) { const l = (t - .2 * i) / (1 - .2 * i); if (l <= 0) continue; c.strokeStyle = rgba(.55 * (1 - l) ** 1.5); c.lineWidth = Math.max(1, r.h * .032 * (1 - .4 * l)); c.beginPath(); c.arc(tx, ty, far * (.1 + .85 * eo(l)), 0, 7); c.stroke(); } });
    else if (fx === 'HEARTS') {
      const x = cx + r.w * .12 * Math.sin(2 * Math.PI * (t * .8 + rnd(p.seed, 2))), y = cy - r.h * (.2 + .85 * eo(t)), a = r.h * .2 * (.75 + .3 * Math.min(1, t / .2)), h = a / 2;
      c.fillStyle = rgba(Math.min(1, t / .06) * (1 - t) ** 1.2); c.beginPath(); c.moveTo(x, y + h);
      c.bezierCurveTo(x - a * .95, y + h * .1, x - a * .55, y - h * 1.25, x, y - h * .45); c.bezierCurveTo(x + a * .55, y - h * 1.25, x + a * .95, y + h * .1, x, y + h); c.fill();
    }
    else if (fx === 'UNDERLINE') { const y = cy + r.h * .42, half = r.w * .38 * eo(Math.min(1, t / .5)); glow(cx, y, r.w * .5, .3 * (1 - t) ** 2); line(cx - half, y, cx + half, y, r.h * .05, .85 * (t < .5 ? 1 : (1 - t) / .5)); }
    else glow(cx, cy - r.h * .18, max * .45, .26 * (1 - t) ** 2);
  }

  // ---- state
  let fam = 'light', idx = 0, theme = T.light[0], prev = null, reveal = 1, origin = [KW / 2, KH / 2], minute = 1110, userTime = false;
  let visible = false, playing = !still, dirty = true, raf = 0, last = 0, phase = 0, run = 0, tour = true, idleUntil = 0;
  const lookNow = t => t.t ? lookAt(t.t, Math.floor(minute / 10) * 10) : t.look;
  const buf = document.createElement('canvas'), bx = buf.getContext('2d');
  let scale = 1;
  function size() {
    const w = cv.clientWidth, d = Math.min(3, devicePixelRatio || 1); if (!w) return;
    scale = w * d / KW;
    [cv, buf].forEach(e => { e.width = Math.round(KW * scale); e.height = Math.round(KH * scale); });
    phone.style.setProperty('--kbh', cv.clientHeight + 'px'); dirty = true; tick();
  }
  function draw() {
    // Two themes meet only during a change: the new one spreads over the old in a circle.
    ctx.setTransform(1, 0, 0, 1, 0, 0); ctx.clearRect(0, 0, cv.width, cv.height);
    const put = (t, clip) => {
      bx.setTransform(scale, 0, 0, scale, 0, 0); paint(bx, t, lookNow(t), phase);
      ctx.setTransform(scale, 0, 0, scale, 0, 0); ctx.save();
      if (clip) { ctx.beginPath(); ctx.arc(origin[0], origin[1], eo(reveal) * 470, 0, 7); ctx.clip(); ctx.clearRect(0, 0, KW, KH); }
      ctx.drawImage(buf, 0, 0, KW, KH); ctx.restore();
    };
    if (reveal < 1 && prev) { put(prev); put(theme, true); } else put(theme);
    const now = performance.now();
    ctx.setTransform(scale, 0, 0, scale, 0, 0);
    shots = shots.filter(s => now - s.at < s.dur);
    shots.forEach(s => effect(ctx, s, Math.max(0, (now - s.at) / s.dur)));
  }
  function springs(dt) {
    const sp = SPRING[theme.fx]; let moving = false;
    for (const k of KEYS) {
      const to = k.down;
      if (sp) {
        const [, , ks, kd, us, ud] = sp, s = to ? ks : us, d = to ? kd : ud;
        for (let left = Math.min(100, dt); left > 0; left -= 4) { const h = Math.min(4, left) / 1000; k.vel += (-s * (k.pos - to) - d * k.vel) * h; k.pos += k.vel * h; }
        k.pos = Math.max(-.8, Math.min(1.2, k.pos));
        if (Math.abs(k.pos - to) < .01 && Math.abs(k.vel) < .1) { k.pos = to; k.vel = 0; }
      } else { k.vel = 0; k.pos = to ? Math.min(1, k.pos + dt / 40) : Math.max(0, k.pos - dt / 140); }
      if (k.pos !== to) moving = true;
    }
    return moving;
  }
  const alive = () => dirty || reveal < 1 || shots.length || (playing && (theme.dr || (theme.t && !userTime)));
  function frame(now) {
    raf = 0; const dt = Math.min(60, now - last || 16); last = now;
    const moving = springs(dt);
    if (reveal < 1) { reveal = Math.min(1, reveal + dt / 750); if (reveal === 1) prev = null; }
    if (playing) {
      phase = (phase + dt / 11000) % 1;
      if (theme.t && !userTime) { minute = (minute + dt * 1440 / 20000) % 1440; showTime(); }
    }
    dirty = false; draw();
    if (visible && (moving || alive())) tick(); else last = 0;
  }
  function tick() { if (!raf) raf = requestAnimationFrame(frame); }

  // ---- pressing keys
  function press(k, tx, ty) {
    const r = rectOf(k, theme);
    k.down = 1; setTimeout(() => { k.down = 0; dirty = true; tick(); }, 95);
    if (theme.fx && !still) {
      const now = performance.now(), c = [r.x + r.w / 2, r.y + r.h / 2], near = lastShot && now - lastShot.at < 700 && Math.hypot(c[0] - lastShot.c[0], c[1] - lastShot.c[1]) <= r.w * 6;
      const s = { at: now, dur: DUR[theme.fx], fx: theme.fx, col: px(theme.ec) || theme.look.c[7], r, rad: Math.min(theme.r, r.h / 2), tx: tx ?? c[0], ty: ty ?? c[1], seed: ++seed, from: near ? lastShot.c : null };
      shots.push(s); if (shots.length > 8) shots.shift(); lastShot = { at: now, c };
    }
    origin = [r.x + r.w / 2, r.y + r.h / 2]; dirty = true; tick();
  }
  let mine = '';
  cv.addEventListener('pointerdown', e => {
    const b = cv.getBoundingClientRect(), x = (e.clientX - b.left) / b.width * KW, y = (e.clientY - b.top) / b.height * KH;
    const k = KEYS.find(k => x >= k.x && x < k.x + k.w && y >= k.y && y < k.y + CELL); if (!k) return;
    run++; tour = false; clearTimeout(idleUntil); idleUntil = setTimeout(() => { mine = ''; if (visible && playing) type(); }, 5000);
    strip = ['', '', '']; byId[' '].label = 'English';
    if (k.id.length === 1) mine += k.id; else if (k.id === 'back') mine = mine.slice(0, -1); else if (k.id === 'enter') mine = '';
    mine = mine.slice(-26); field.textContent = mine; press(k, x, y);
  });

  // ---- typing by itself
  let talk = 0;
  async function type() {
    const me = ++run, sleep = ms => new Promise((ok, no) => setTimeout(() => me === run && visible && playing ? ok() : no('stop'), ms));
    byId[' '].label = 'অভ্র';
    try {
      for (;;) {
        const words = fam === 'fest' ? FTALK[FEST[theme.n][2]] : TALK[talk++ % TALK.length];
        let done = ''; field.textContent = ''; strip = ['', '', '']; dirty = true; tick();
        await sleep(500);
        for (const w of words) {
          const [keys, steps, other] = W[w], out = steps.split(' ');
          for (let i = 0; i < keys.length; i++) {
            press(byId[keys[i]]); field.textContent = done + out[i];
            strip = [other, out[i], keys.slice(0, i + 1)]; if (i < keys.length - 1) strip[0] = '';
            await sleep(165 + (i * 37) % 70);
          }
          done += out[out.length - 1] + ' '; press(byId[' ']); field.textContent = done; strip = ['', '', '']; await sleep(230);
        }
        await sleep(900);
        press(byId.enter); field.textContent = ''; await sleep(350);
        if (tour) { next(); return; }
      }
    } catch (e) { if (e !== 'stop') throw e; }
  }
  // Untouched, the showcase walks through every kind: two themes each, then the next kind.
  let step = 0;
  function next() {
    const order = tabs.map(b => b.dataset.fam);
    step++; const f = step % 2 ? fam : order[(order.indexOf(fam) + 1) % order.length];
    choose(f, f === fam ? (idx + 1) % T[f].length : 0);
  }

  // ---- choosing
  function showTime() {
    const m = Math.floor(minute / 10) * 10, h = Math.floor(m / 60);
    clock.textContent = `${h % 12 || 12}:${String(m % 60).padStart(2, '0')} ${h < 12 ? 'am' : 'pm'}`;
    if (document.activeElement !== slider || !userTime) slider.value = m;
    slider.setAttribute('aria-valuetext', clock.textContent);
    const day = Math.max(0, Math.min(1, 1 - Math.abs(minute - 750) / 420)), dusk = Math.max(0, 1 - Math.min(Math.abs(minute - 390), Math.abs(minute - 1100)) / 110);
    const a = (minute - 360) / 750, up = a >= 0 && a <= 1, p = up ? a : ((minute - 1110 + 1440) % 1440) / 690;
    sky.style.setProperty('--day', Math.sqrt(day).toFixed(3)); sky.style.setProperty('--dusk', dusk.toFixed(3));
    sky.style.setProperty('--x', (p * 100).toFixed(1) + '%'); sky.style.setProperty('--y', (52 - Math.sin(Math.PI * p) * 34).toFixed(1) + '%'); sky.classList.toggle('moon', !up);
    phone.dataset.dark = lookNow(theme).d;
  }
  const sketches = new Map();
  function sketch(t) {
    if (sketches.has(t)) return sketches.get(t);
    const c = document.createElement('canvas'), x = c.getContext('2d'); c.width = 300; c.height = Math.round(300 * (KH - 34) / KW);
    const s = 300 / KW, b = document.createElement('canvas'); b.width = 300; b.height = Math.ceil(KH * s);
    const y = b.getContext('2d'), L = t.t ? null : t.look;
    const one = (lk, half) => { y.setTransform(s, 0, 0, s, 0, 0); paint(y, t, lk, 0, true); x.save(); if (half) { x.beginPath(); x.moveTo(300, 0); x.lineTo(300, c.height); x.lineTo(120, c.height); x.lineTo(180, 0); x.clip(); } x.drawImage(b, 0, -34 * s); x.restore(); };
    if (t.b) { const g = x.createLinearGradient(0, 0, 300, 120); g.addColorStop(0, '#f7b267'); g.addColorStop(.5, '#e86a92'); g.addColorStop(1, '#5b8def'); x.fillStyle = g; x.fillRect(0, 0, 300, c.height); }
    if (L) one(L); else { one(lookAt(t.t, 720)); one(lookAt(t.t, 1290), true); }
    sketches.set(t, c); return c;
  }
  function fillRail() {
    rail.replaceChildren(...T[fam].map((t, i) => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'ts-sw'; b.style.setProperty('--i', i);
      if (fam === 'fest') b.lang = 'bn';
      const s = document.createElement('span'); s.textContent = t.n; b.append(sketch(t), s);
      b.addEventListener('click', () => { hands(); choose(fam, i); });
      return b;
    }));
    rail.scrollLeft = 0;
  }
  const hands = () => { tour = false; };
  function choose(f, i) {
    const newFam = f !== fam || !rail.children.length;
    if (T[f][i] !== theme) { prev = theme; reveal = still ? 1 : 0; shots = []; }
    fam = f; idx = i; theme = T[f][i]; KEYS.forEach(k => { k.pos = Math.max(0, Math.min(1, k.pos)); });
    if (newFam) { fillRail(); tabs.forEach(b => b.setAttribute('aria-pressed', String(b.dataset.fam === f))); const on = tabs.find(b => b.dataset.fam === f), box = on.parentElement; box.scrollTo({ left: on.offsetLeft - 20, behavior: still ? 'auto' : 'smooth' }); }
    [...rail.children].forEach((b, k) => b.setAttribute('aria-pressed', String(k === i)));
    const sw = rail.children[i]; if (rail.scrollWidth > rail.clientWidth) rail.scrollTo({ left: sw.offsetLeft - 20, behavior: still ? 'auto' : 'smooth' });
    nameEl.textContent = theme.n; nameEl.lang = f === 'fest' ? 'bn' : 'en';
    lineEl.textContent = f === 'fest' ? FEST[theme.n][1] : SAY[theme.n] || FX[theme.fx] || LINES[f];
    phone.dataset.fam = f; phone.dataset.dark = lookNow(theme).d; timeBox.hidden = f !== 'time';
    phone.style.setProperty('--blur', (theme.b || 0) + 'px');
    root.style.setProperty('--ts-accent', css(theme.look.c[7]));
    if (f === 'fest') { fest.firstElementChild.textContent = theme.n; fest.lastElementChild.textContent = FEST[theme.n][0]; const L = theme.look.c; fest.style.background = `linear-gradient(${css(L[4])}, ${css(L[0])})`; fest.style.color = css(L[5]); fest.style.setProperty('--fa', css(L[7])); }
    if (f === 'time') { if (newFam) { userTime = false; minute = 330; } showTime(); }
    dirty = true; tick();
    if (visible && playing) type(); else if (!playing) rest();
  }
  // Nothing moving: a finished sentence in the field.
  function rest() { run++; const w = fam === 'fest' ? FTALK[FEST[theme.n][2]] : TALK[0]; field.textContent = w.map(x => W[x][1].split(' ').pop()).join(' '); const l = W[w[w.length - 1]]; strip = [l[2], l[1].split(' ').pop(), l[0]]; dirty = true; tick(); }
  tabs.forEach(b => b.addEventListener('click', () => { hands(); choose(b.dataset.fam, 0); }));
  slider.addEventListener('input', () => { hands(); userTime = true; minute = +slider.value; showTime(); dirty = true; tick(); });
  const setPlay = on => { playing = on; playBtn.setAttribute('aria-pressed', String(!on)); playBtn.querySelector('span').textContent = on ? 'Pause' : 'Play'; phone.classList.toggle('paused', !on); };
  playBtn.addEventListener('click', () => { setPlay(!playing); if (playing) { tour = true; userTime = false; type(); tick(); } else rest(); });
  if (still) playBtn.hidden = true;

  setPlay(playing); choose('light', 0); rest();
  new ResizeObserver(size).observe(cv); size();
  document.fonts?.ready.then(() => { dirty = true; tick(); });
  new IntersectionObserver(([e]) => {
    if (e.isIntersecting && !visible) { visible = true; phone.classList.add('on'); tick(); if (playing) type(); }
    else if (!e.isIntersecting && visible) { visible = false; run++; phone.classList.remove('on'); }
  }, { threshold: .15 }).observe(phone);
})();
