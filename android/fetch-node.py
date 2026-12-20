import gzip, os, re, shutil, subprocess, sys, tempfile, urllib.request

abi, out = sys.argv[1], sys.argv[2]
arch = {"arm64-v8a": "aarch64", "x86_64": "x86_64"}[abi]
base = "https://packages.termux.dev/apt/termux-main/"
skip = {"libc.so", "libm.so", "libdl.so", "liblog.so", "libz.so", "libandroid.so"}


def fetch(url, path):
    with urllib.request.urlopen(url, timeout=120) as r, open(path, "wb") as f:
        shutil.copyfileobj(r, f)


work = tempfile.mkdtemp()
fetch(f"{base}dists/stable/main/binary-{arch}/Packages.gz", f"{work}/p.gz")
index = {}
for block in gzip.open(f"{work}/p.gz", "rt", errors="replace").read().split("\n\n"):
    fields = dict(re.findall(r"^([A-Za-z-]+): (.*)$", block, re.M))
    if "Package" in fields:
        index[fields["Package"]] = fields

todo, seen = ["nodejs", "curl", "ca-certificates", "proot"], set()
while todo:
    name = todo.pop()
    if name in seen or name not in index:
        continue
    seen.add(name)
    for dep in index[name].get("Depends", "").split(","):
        dep = re.sub(r"\(.*?\)", "", dep.split("|")[0]).strip()
        if dep:
            todo.append(dep)

root = f"{work}/root"
for name in sorted(seen):
    deb = f"{work}/{name}.deb"
    fetch(base + index[name]["Filename"], deb)
    subprocess.run(["dpkg-deb", "-x", deb, root], check=True)
print("packages:", " ".join(sorted(seen)))

usr = f"{root}/data/data/com.termux/files/usr"
libs = f"{out}/libs"
os.makedirs(libs, exist_ok=True)
shutil.copy(f"{usr}/bin/node", f"{out}/libnode.so")
shutil.copy(f"{usr}/bin/curl", f"{out}/libcurl_exe.so")
shutil.copy(f"{usr}/bin/proot", f"{out}/libproot.so")
shutil.copy(f"{usr}/libexec/proot/loader", f"{out}/libproot_loader.so")
for cert in (f"{usr}/etc/tls/cert.pem", f"{usr}/etc/ssl/certs/ca-certificates.crt"):
    if os.path.exists(cert):
        shutil.copy(os.path.realpath(cert), f"{libs}/cert.pem")
        break
else:
    print("missing: cert.pem")

index_lib = {}
for dirpath, _, files in os.walk(f"{usr}/lib"):
    if "/node_modules" in dirpath or "/python" in dirpath:
        continue
    for file in files:
        index_lib.setdefault(file, os.path.join(dirpath, file))

queue, done = [f"{out}/libnode.so", f"{out}/libcurl_exe.so", f"{out}/libproot.so"], set()
while queue:
    elf = queue.pop()
    needed = re.findall(r"\(NEEDED\)\s+Shared library: \[(.+?)\]", subprocess.run(["readelf", "-d", elf], capture_output=True, text=True).stdout)
    for lib in needed:
        if lib in done or lib in skip:
            continue
        done.add(lib)
        source = index_lib.get(lib)
        if not source:
            print("missing:", lib)
            continue
        shutil.copy(os.path.realpath(source), f"{libs}/{lib}")
        queue.append(f"{libs}/{lib}")
subprocess.run(["strip", "--strip-unneeded", f"{out}/libnode.so"], check=False)
print("libs:", " ".join(sorted(done)))
