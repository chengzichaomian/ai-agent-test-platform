param(
    [Parameter(Mandatory = $true)][string]$ProjectDir,
    [string]$Goal = 'clean package -DskipTests'
)

# 构建封装：直接以 java 启动 Maven classworlds，仅使用公共 Maven Central。
# 日志实时写入 $env:TEMP\zk-build.out / .err，便于在另一个窗口跟踪进度。

$ErrorActionPreference = 'Stop'
$M2_HOME = 'D:\maven\apache-maven-3.6.3-bin\apache-maven-3.6.3'
$JAVA = 'D:\jdk21\microsoft-jdk-21.0.5-windows-x64\jdk-21.0.5+11\bin\java.exe'
if (-not (Test-Path $JAVA)) { $JAVA = Join-Path $env:JAVA_HOME 'bin\java.exe' }
$SETTINGS = Join-Path $ProjectDir 'tools\maven-settings.xml'
$OUT = Join-Path $env:TEMP 'zk-build.out'
$ERR = Join-Path $env:TEMP 'zk-build.err'

$argsLine = '-classpath "' + $M2_HOME + '\boot\plexus-classworlds-2.6.0.jar" ' +
    '-Dmaven.home="' + $M2_HOME + '" ' +
    '-Dmaven.multiModuleProjectDirectory="' + $ProjectDir + '" ' +
    '-Dclassworlds.conf="' + $M2_HOME + '\conf\classworlds.conf" ' +
    'org.codehaus.plexus.classworlds.launcher.Launcher ' +
    '--batch-mode --settings "' + $SETTINGS + '" ' +
    '-f "' + (Join-Path $ProjectDir 'pom.xml') + '" ' + $Goal

$env:MAVEN_HOME = $M2_HOME
$p = Start-Process -FilePath $JAVA -ArgumentList $argsLine -WorkingDirectory $ProjectDir `
    -RedirectStandardOutput $OUT -RedirectStandardError $ERR -PassThru -NoNewWindow

$p.WaitForExit()
"exit=$($p.ExitCode)"
Select-String -Path $OUT, $ERR -Pattern 'BUILD|ERROR|Building jar' | Select-Object -Last 12 | ForEach-Object { $_.Line }
