package com.example.shizuku;

interface IShellUserService {
    // Required by Shizuku server to cleanly terminate UserService process
    void destroy() = 16777114;

    int setPackageEnabled(String packageName, boolean enabled) = 1;
    String getLastError() = 2;
}
