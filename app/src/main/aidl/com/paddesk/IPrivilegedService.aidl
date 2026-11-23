package com.paddesk;

interface IPrivilegedService {
    // Transaction id reserved by Shizuku for destroy().
    void destroy() = 16777114;

    // Runs a shell command with Shizuku's (ADB shell) privileges and returns stdout (+ stderr).
    String exec(String command) = 1;
}
