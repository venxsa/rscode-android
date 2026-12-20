import io, re, sys, tarfile, urllib.request, zipfile

abi, out = sys.argv[1], sys.argv[2]
arch = {"arm64-v8a": "aarch64", "x86_64": "x86_64"}[abi]
base = f"https://dl-cdn.alpinelinux.org/alpine/latest-stable/releases/{arch}/"
index = urllib.request.urlopen(base + "latest-releases.yaml", timeout=120).read().decode()
name = re.search(r"file: (alpine-minirootfs-[^\s]+\.tar\.gz)", index).group(1)
data = urllib.request.urlopen(base + name, timeout=300).read()
links = []
with tarfile.open(fileobj=io.BytesIO(data)) as tar, zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as zf:
    for member in tar.getmembers():
        path = member.name.lstrip("./")
        if not path:
            continue
        if member.issym():
            links.append(f"{path}\t{member.linkname}")
        elif member.islnk():
            source = tar.getmember(member.linkname)
            zf.writestr(path, tar.extractfile(source).read())
        elif member.isfile():
            zf.writestr(path, tar.extractfile(member).read())
    zf.writestr("etc/resolv.conf", "nameserver 8.8.8.8\nnameserver 1.1.1.1\n")
    zf.writestr("etc/profile.d/00-rscode.sh", """if [ ! -f /var/lib/rscode-setup ] && [ -z "$RSCODE_SETUP_TRIED" ]; then
  export RSCODE_SETUP_TRIED=1
  echo "RSCode: installing git, bash, ssh, curl, nano (needs network)"
  if apk add --no-cache bash git openssh-client curl nano less ncurses; then mkdir -p /var/lib && touch /var/lib/rscode-setup; else echo "Setup failed, it will retry on the next terminal"; fi
fi
if [ -x /bin/bash ] && [ -z "$BASH_VERSION" ]; then exec /bin/bash -l; fi
""")
    zf.writestr("etc/profile.d/10-prompt.sh", "PS1='\\[\\e[32m\\]\\w\\[\\e[0m\\] \\$ '\n")
    zf.writestr("links.tsv", "\n".join(links) + "\n")
print("rootfs:", name, len(links), "links")
