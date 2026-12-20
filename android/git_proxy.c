#include <stdlib.h>
#include <unistd.h>

int main(int argc, char **argv) {
    const char *proot = getenv("RSCODE_PROOT");
    const char *root = getenv("RSCODE_ROOTFS");
    const char *home = getenv("HOME");
    if (!proot || !root) return 127;
    char *args[argc + 32];
    int n = 0, i;
    char cwd[4096];
    args[n++] = (char *)proot;
    args[n++] = "--kill-on-exit";
    args[n++] = "--link2symlink";
    args[n++] = "-0";
    args[n++] = "-r";
    args[n++] = (char *)root;
    args[n++] = "-b";
    args[n++] = "/dev";
    args[n++] = "-b";
    args[n++] = "/proc";
    args[n++] = "-b";
    args[n++] = "/storage";
    if (home) {
        args[n++] = "-b";
        args[n++] = (char *)home;
    }
    if (getcwd(cwd, sizeof cwd)) {
        args[n++] = "-w";
        args[n++] = cwd;
    }
    args[n++] = "/usr/bin/env";
    args[n++] = "-u";
    args[n++] = "LD_LIBRARY_PATH";
    args[n++] = "HOME=/root";
    args[n++] = "/usr/bin/git";
    for (i = 1; i < argc; i++) args[n++] = argv[i];
    args[n] = 0;
    setenv("PROOT_NO_SECCOMP", "1", 1);
    execv(proot, args);
    return 127;
}
