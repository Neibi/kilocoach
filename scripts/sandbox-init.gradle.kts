// Init-Script für die Sandbox (D-2), von scripts/gradle.sh per -I übergeben. Es verlegt das
// Build-Verzeichnis jedes Projekts - auch das des included build "build-logic" - nach
// $HOME/kilocoach-build/<Buildname>/<Projektpfad>, damit im Repo keine build/-Ordner entstehen
// und der Ordner unter Windows (Android Studio) unberührt bleibt. Der Buildname im Pfad verhindert
// Kollisionen zwischen Haupt- und included build.
val outRoot = File(System.getProperty("user.home"), "kilocoach-build")

allprojects {
    val buildName = gradle.rootProject.name
    val relPath = if (path == ":") "_root" else path.removePrefix(":").replace(':', '/')
    layout.buildDirectory.set(File(outRoot, "$buildName/$relPath"))
}
