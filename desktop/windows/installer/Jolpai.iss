; The installer of Jolpai for Windows (Inno Setup 6.3 or later). build.ps1 runs it.
#ifndef Version
  #define Version "0.0.0"
#endif

[Setup]
; Never change AppId: it is how an update finds the installed Jolpai.
AppId={{B7C6B7E4-1E0B-4C39-9B43-6E9D0C6C1F52}
AppName=Jolpai Keyboard
AppVersion={#Version}
AppPublisher=Md Yeamin Talukder
AppPublisherURL=https://yeamin-talukder.github.io/jolpai-keyboard/
AppSupportURL=https://github.com/Yeamin-Talukder/jolpai-keyboard/issues
DefaultDirName={autopf}\Jolpai
DisableDirPage=yes
DisableProgramGroupPage=yes
LicenseFile=..\..\..\LICENSE
OutputDir=..\dist
OutputBaseFilename=Jolpai-{#Version}-Setup
SetupIconFile=..\resources\Jolpai.ico
UninstallDisplayIcon={app}\Jolpai.exe
WizardStyle=modern
Compression=lzma2/max
SolidCompression=yes
; Windows loads an input method into every app, so it must be installed for the whole computer.
PrivilegesRequired=admin
ArchitecturesAllowed=x64os
ArchitecturesInstallIn64BitMode=x64os
MinVersion=10.0.14393
; Every open app has the input method loaded: don't ask to close them all. Files in use are
; replaced at the next restart instead.
CloseApplications=no

[Files]
Source: "..\dist\Jolpai\*"; DestDir: "{app}"; Excludes: "JolpaiTip.dll,JolpaiTip32.dll"; Flags: recursesubdirs ignoreversion restartreplace uninsrestartdelete
Source: "..\dist\Jolpai\JolpaiTip.dll"; DestDir: "{app}"; Flags: ignoreversion restartreplace uninsrestartdelete regserver 64bit
Source: "..\dist\Jolpai\JolpaiTip32.dll"; DestDir: "{app}"; Flags: ignoreversion restartreplace uninsrestartdelete regserver 32bit

[Icons]
Name: "{autoprograms}\Jolpai Keyboard"; Filename: "{app}\Jolpai.exe"

[Registry]
; The engine starts with Windows, so the first word is ready.
Root: HKLM; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: string; ValueName: "JolpaiKeyboard"; ValueData: """{app}\Jolpai.exe"" --background"; Flags: uninsdeletevalue

[Run]
; As the person installing, not as administrator: these are their keyboards and their learned words.
Filename: "{app}\Jolpai.exe"; Parameters: "--enable"; Flags: runasoriginaluser runhidden
Filename: "{app}\Jolpai.exe"; Parameters: "--background"; Flags: runasoriginaluser nowait
Filename: "{app}\Jolpai.exe"; Description: "Open Jolpai"; Flags: runasoriginaluser nowait postinstall skipifsilent

[UninstallRun]
Filename: "{app}\Jolpai.exe"; Parameters: "--disable"; Flags: runhidden; RunOnceId: "DisableKeyboards"
Filename: "{app}\Jolpai.exe"; Parameters: "--quit"; Flags: runhidden; RunOnceId: "QuitJolpai"

[Code]
{ An update: close the running Jolpai first, so its files can be replaced. }
function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  ResultCode: Integer;
begin
  if FileExists(ExpandConstant('{app}\Jolpai.exe')) then
    Exec(ExpandConstant('{app}\Jolpai.exe'), '--quit', '', SW_HIDE, ewWaitUntilTerminated, ResultCode);
  Result := '';
end;
