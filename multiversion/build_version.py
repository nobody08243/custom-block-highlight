import os, sys, json, shutil, subprocess, tempfile

ROOT = os.path.dirname(os.path.abspath(__file__))
SCRATCH = os.environ.get("CBH_BUILD_DIR") or (r"C:\Users\nobody\AppData\Local\hermes\cache\scratch\cbh_build"
        if os.name == "nt" else os.path.join(tempfile.gettempdir(), "cbh_build"))
VERSIONS = json.load(open(os.path.join(ROOT, "versions.json"), encoding="utf-8"))

SETTINGS = """pluginManagement {
    repositories {
        maven { name = 'Fabric'; url = 'https://maven.fabricmc.net/' }
        mavenCentral()
        gradlePluginPortal()
    }
}
rootProject.name = 'custom-block-highlight-__KEY__'
"""

NEWLOOM_DEPS = """dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"
    implementation "net.fabricmc:fabric-loader:${project.loader_version}"
    implementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"
    implementation "fi.dy.masa.malilib:malilib-fabric-${project.minecraft_version_out}:${project.malilib_version}"
    compileOnly "fi.dy.masa.litematica:litematica-fabric-${project.minecraft_version_out}:${project.litematica_version}"
    compileOnly "com.terraformersmc:modmenu:${project.modmenu_version}"
    compileOnly "org.lwjgl:lwjgl-glfw:3.4.1"
}"""

OLD_DEPS = """dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"
    __MAPS__
    modImplementation "net.fabricmc:fabric-loader:${project.loader_version}"
    modImplementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"
    modImplementation "fi.dy.masa.malilib:malilib-fabric-${project.minecraft_version_out}:${project.malilib_version}"
    __LIT__
    __MODMENU__
}"""

GRADLE_TMPL = """plugins {
    __PLUGIN__
    id 'maven-publish'
}

version = project.mod_version
group = project.maven_group

base { archivesName = project.archives_base_name }

repositories {
    maven { url = "https://masa.dy.fi/maven/sakura-ryoko"
        content { includeGroupAndSubgroups("fi.dy.masa") } }
    maven { url = "https://maven.fallenbreath.me/releases" }
    maven { url = "https://maven.terraformersmc.com/releases" }
    maven { url = "https://jitpack.io" }
}

__DEPS__

processResources {
    def version = project.version
    inputs.property "version", version
    filesMatching("fabric.mod.json") { expand "version": version }
}

def jv = __JV__
tasks.withType(JavaCompile).configureEach {
    it.options.release = jv
    it.options.encoding = "UTF-8"
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(jv)
    targetCompatibility = JavaVersion.toVersion(jv)
}
"""

# ---- CI-only smoke-test initializer (injected only when CBH_SMOKE=1; never shipped) ----
SMOKE_OPEN = {
    "yarn": (
        "net.minecraft.client.MinecraftClient.getInstance().setScreen(new GuiConfigs());",
        "net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();\n"
        "\t\t\t\tmc.setScreen(new BlockPickerScreen(mc.currentScreen));",
        "net.minecraft.client.MinecraftClient.getInstance().setScreen(null);",
    ),
    "mojang": (
        "net.minecraft.client.Minecraft.getInstance().setScreen(new GuiConfigs());",
        "net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();\n"
        "\t\t\t\tmc.setScreen(new BlockPickerScreen(mc.screen));",
        "net.minecraft.client.Minecraft.getInstance().setScreen(null);",
    ),
    "mojang262": (
        "net.minecraft.client.Minecraft.getInstance().gui.setScreen(new GuiConfigs());",
        "net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();\n"
        "\t\t\t\tmc.gui.setScreen(new BlockPickerScreen(mc.gui.screen()));",
        "net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);",
    ),
}

SMOKE_TMPL = """package com.customblockhighlight;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** CI smoke test: only injected when CBH_SMOKE=1. Opens config + block picker screens, then exits. */
public final class SmokeTest implements ClientModInitializer {
	private int ticks;

	@Override
	public void onInitializeClient() {
		System.out.println("[CBH-SMOKE] initializer start");
		String[] classes = {
			"com.customblockhighlight.BlockScanner",
			"com.customblockhighlight.LinkFocus",
			"com.customblockhighlight.LitematicaLink",
			"com.customblockhighlight.RegionFileSearch",
			"com.customblockhighlight.SelectionSource",
			"com.customblockhighlight.Targets",
			"com.customblockhighlight.compat.BlockCompat",
			"com.customblockhighlight.hud.HudOverlay",
			"com.customblockhighlight.render.MalilibBoxRenderer",
			"com.customblockhighlight.render.ThroughWallRenderer"
		};
		for (String cn : classes) {
			try {
				Class.forName(cn);
				System.out.println("[CBH-SMOKE] class ok: " + cn);
			} catch (Throwable t) {
				System.out.println("[CBH-SMOKE] FAIL class " + cn);
				t.printStackTrace(System.out);
				System.out.flush();
				System.exit(2);
			}
		}
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			this.ticks++;
			if (this.ticks == 200) {
				System.out.println("[CBH-SMOKE] opening config screen");
				__OPEN_CONFIG__
			} else if (this.ticks == 260) {
				System.out.println("[CBH-SMOKE] opening block picker");
				__OPEN_PICKER__
			} else if (this.ticks == 320) {
				System.out.println("[CBH-SMOKE] closing screens");
				__CLOSE__
			} else if (this.ticks == 340) {
				System.out.println("[CBH-SMOKE] OK");
				System.out.flush();
				System.exit(0);
			}
		});
	}
}
"""


def smoke_group(v):
    if v.get("yarn"):
        return "yarn"
    if v["group"] == "mojang262":
        return "mojang262"
    return "mojang"


def gradle_for(key, v):
    newloom = v["mc"].startswith("26.")
    if newloom:
        plugin = "id 'net.fabricmc.fabric-loom' version '%s'" % v["loom"]
        deps = NEWLOOM_DEPS
    elif v.get("yarn"):
        plugin = "id 'fabric-loom' version '%s'" % v["loom"]
        deps = OLD_DEPS.replace("__MAPS__", 'mappings "net.fabricmc:yarn:%s:v2"' % v["yarn"])
    else:
        plugin = "id 'net.fabricmc.fabric-loom-remap' version '%s'" % v["loom"]
        deps = OLD_DEPS.replace("__MAPS__", "mappings loom.officialMojangMappings()")
    lit = ('modCompileOnly "fi.dy.masa.litematica:litematica-fabric-${project.minecraft_version_out}:${project.litematica_version}"'
           if v.get("litematica") else "")
    deps = deps.replace("__LIT__", lit)
    mm = ('modCompileOnly "com.terraformersmc:modmenu:${project.modmenu_version}"' if v.get("modmenu") else "")
    deps = deps.replace("__MODMENU__", mm)
    return GRADLE_TMPL.replace("__PLUGIN__", plugin).replace("__DEPS__", deps).replace("__JV__", str(v.get("javav", 21)))


def props(key, v):
    ver = "2.5.9+mc" + key
    return "\n".join([
        "org.gradle.jvmargs=-Xmx2G",
        "org.gradle.parallel=true",
        "org.gradle.configuration-cache=false",
        "mod_version=" + ver,
        "minecraft_version=" + v["mc"],
        "minecraft_version_out=" + v["mc_out"],
        "loader_version=" + v["loader"],
        "fabric_api_version=" + v["fapi"],
        "malilib_version=" + v["malilib"],
        "litematica_version=" + v["litematica"],
        "modmenu_version=" + v.get("modmenu", ""),
        "maven_group=com.customblockhighlight",
        "archives_base_name=custom-block-highlight",
        "",
    ])


def prepare(key):
    v = VERSIONS[key]
    outdir = os.path.join(SCRATCH, key)
    if os.path.isdir(outdir):
        shutil.rmtree(outdir)
    srcmain = os.path.join(outdir, "src", "main")
    gdir = os.path.join(ROOT, "shared", v["group"])
    shutil.copytree(os.path.join(gdir, "java"), os.path.join(srcmain, "java"))
    shutil.copytree(os.path.join(gdir, "resources"), os.path.join(srcmain, "resources"))
    ov = os.path.join(ROOT, "overlays", key)
    if os.path.isdir(ov):
        for sub in ("java", "resources"):
            od = os.path.join(ov, sub)
            if os.path.isdir(od):
                shutil.copytree(od, os.path.join(srcmain, sub), dirs_exist_ok=True)
    fm = os.path.join(srcmain, "resources", "fabric.mod.json")
    j = json.load(open(fm, encoding="utf-8"))
    j["depends"]["minecraft"] = v["mcdep"]
    j["depends"]["fabricloader"] = v.get("loaderdep", ">=0.18.0")
    j["depends"]["java"] = ">=%d" % v.get("javav", 21)
    if os.environ.get("CBH_SMOKE") == "1":
        open_cfg, open_picker, close = SMOKE_OPEN[smoke_group(v)]
        code = SMOKE_TMPL.replace("__OPEN_CONFIG__", open_cfg).replace("__OPEN_PICKER__", open_picker).replace("__CLOSE__", close)
        open(os.path.join(srcmain, "java", "com", "customblockhighlight", "SmokeTest.java"), "w", encoding="utf-8").write(code)
        ep = j.setdefault("entrypoints", {}).setdefault("client", [])
        if "com.customblockhighlight.SmokeTest" not in ep:
            ep.append("com.customblockhighlight.SmokeTest")
    json.dump(j, open(fm, "w", encoding="utf-8"), ensure_ascii=False, indent="\t")
    open(os.path.join(outdir, "gradle.properties"), "w", encoding="utf-8").write(props(key, v))
    open(os.path.join(outdir, "settings.gradle"), "w", encoding="utf-8").write(SETTINGS.replace("__KEY__", key))
    open(os.path.join(outdir, "build.gradle"), "w", encoding="utf-8").write(gradle_for(key, v))
    return outdir


def ensure_gradle(ver):
    """Download & extract a Gradle distribution into SCRATCH/.tools if needed; returns gradle executable."""
    import urllib.request, zipfile
    tools = os.path.join(SCRATCH, ".tools")
    gdir = os.path.join(tools, "gradle-" + ver)
    if not os.path.isdir(gdir):
        os.makedirs(tools, exist_ok=True)
        zpath = os.path.join(tools, "gradle-" + ver + "-bin.zip")
        url = "https://services.gradle.org/distributions/gradle-" + ver + "-bin.zip"
        if not os.path.exists(zpath):
            print("downloading", url)
            urllib.request.urlretrieve(url, zpath)
        with zipfile.ZipFile(zpath) as z:
            z.extractall(tools)
        os.remove(zpath)
    exe = os.path.join(gdir, "bin", "gradle.bat" if os.name == "nt" else "gradle")
    if os.name != "nt":
        os.chmod(exe, 0o755)
    return exe


def gradle_cmd(v):
    env = os.environ.copy()
    explicit = os.environ.get("CBH_GRADLE")
    if explicit:
        cmd = [explicit]
    elif v.get("gradle"):
        cmd = [ensure_gradle(v["gradle"])]
    elif os.name == "nt" and os.path.exists(r"D:\gradle\gradle-9.8.2\bin\gradle.bat"):
        cmd = [r"D:\gradle\gradle-9.8.2\bin\gradle.bat"]
    else:
        cmd = [shutil.which("gradle") or "gradle"]
    win_java_new = r"D:\Program Files\Eclipse Adoptium\jdk-27.0.0.35-hotspot"
    win_java_old = r"D:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
    if v.get("gradle"):
        if env.get("CBH_JAVA_17"):
            env["JAVA_HOME"] = env["CBH_JAVA_17"]
        elif os.name == "nt" and os.path.isdir(win_java_old):
            env["JAVA_HOME"] = win_java_old
        elif env.get("JAVA_HOME_17_X64"):
            env["JAVA_HOME"] = env["JAVA_HOME_17_X64"]
    else:
        if env.get("CBH_JAVA_HOME"):
            env["JAVA_HOME"] = env["CBH_JAVA_HOME"]
        elif env.get("CBH_JAVA_25"):
            env["JAVA_HOME"] = env["CBH_JAVA_25"]
        elif os.name == "nt" and os.path.isdir(win_java_new):
            env["JAVA_HOME"] = win_java_new
    if os.name == "nt" and env.get("JAVA_HOME"):
        env["PATH"] = os.path.dirname(cmd[0]) + os.pathsep + os.path.join(env["JAVA_HOME"], "bin") + os.pathsep + env.get("PATH", "")
    return cmd, env


if __name__ == "__main__":
    key = sys.argv[1]
    outdir = prepare(key)
    cmd, env = gradle_cmd(VERSIONS[key])
    smoke = os.environ.get("CBH_SMOKE") == "1"
    if smoke:
        tasks = ["build", "runClient"]
    elif VERSIONS[key]["group"] in ("mojang26", "mojang262", "yarn-1.20"):
        tasks = ["build"]
    else:
        tasks = ["remapJar"]
    extra = [] if smoke else ["--console=plain", "-x", "test"]
    if smoke:
        env["PYTHONUNBUFFERED"] = "1"
        proc = subprocess.Popen(cmd + tasks + extra, cwd=outdir, env=env,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        chunks = []
        for raw in iter(proc.stdout.readline, b""):
            line = raw.decode("utf-8", "replace")
            chunks.append(line)
            sys.stdout.write(line)
            sys.stdout.flush()
        proc.wait()
        out = "".join(chunks)
        rc = proc.returncode
    else:
        p = subprocess.run(cmd + tasks + extra, cwd=outdir, env=env, capture_output=True)
        out = (p.stdout + p.stderr).decode("utf-8", "replace")
        rc = p.returncode
    log = os.path.join(SCRATCH, key + ("-smoke.log" if smoke else ".log"))
    open(log, "w", encoding="utf-8").write(out)
    print("exit", rc, "dir", outdir)
    lines = [l for l in out.splitlines() if ("error:" in l or "错误" in l or "BUILD" in l or "FAILURE" in l or "Could not" in l or "A problem" in l or "CBH-SMOKE" in l or "> " in l or "Exception" in l)]
    print("\n".join(lines[-60:]))
    if smoke and "[CBH-SMOKE] OK" not in out:
        sys.exit(1)
