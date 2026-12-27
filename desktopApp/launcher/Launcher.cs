// Self-contained launcher for the Windows jpackage installer EXE.
// The real jpackage installer is appended to this executable as a payload
// (last 8 bytes = payload length, little-endian). At startup the launcher
// extracts the payload next to itself and sets TMP/TEMP to that folder before
// running it, avoiding "createTempFile(, .tmp, %TEMP%) failed" on systems
// where the security software blocks writes to the system TEMP directory.
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

internal static class Launcher
{
    private static int Main(string[] args)
    {
        try
        {
            return Run(args);
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine(ex);
            MessageBox.Show(ex.Message, "IdeaMemo Installer",
                MessageBoxButtons.OK, MessageBoxIcon.Error);
            return 1;
        }
    }

    private static int Run(string[] args)
    {
        string exePath = Assembly.GetExecutingAssembly().Location;
        string dir = Path.GetDirectoryName(exePath);
        string selfName = Path.GetFileName(exePath);

        // 清理上次运行残留的临时解包文件
        foreach (string old in Directory.GetFiles(dir, "." + selfName + ".*.exe"))
        {
            try { File.Delete(old); } catch { }
        }

        long selfLength = new FileInfo(exePath).Length;
        long payloadLength;
        using (var fs = new FileStream(exePath, FileMode.Open, FileAccess.Read, FileShare.Read))
        {
            if (fs.Length < 8) throw new InvalidOperationException("安装包数据缺失。");
            fs.Seek(-8, SeekOrigin.End);
            var tail = new byte[8];
            ReadExact(fs, tail, 8);
            payloadLength = BitConverter.ToInt64(tail, 0);
        }
        long payloadOffset = selfLength - 8 - payloadLength;
        if (payloadLength < 1024 || payloadOffset < 1024)
            throw new InvalidOperationException("安装包数据缺失或损坏，请重新下载/重新编译。");

        string payload = Path.Combine(dir, "." + selfName + "." + Guid.NewGuid().ToString("N") + ".exe");
        try
        {
            using (var src = new FileStream(exePath, FileMode.Open, FileAccess.Read, FileShare.Read))
            {
                src.Seek(payloadOffset, SeekOrigin.Begin);
                using (var dst = new FileStream(payload, FileMode.CreateNew, FileAccess.Write, FileShare.None))
                {
                    var buf = new byte[1024 * 1024];
                    long remaining = payloadLength;
                    while (remaining > 0)
                    {
                        int n = src.Read(buf, 0, (int)Math.Min(buf.Length, remaining));
                        if (n <= 0) throw new InvalidOperationException("安装包数据不完整。");
                        dst.Write(buf, 0, n);
                        remaining -= n;
                    }
                }
            }

            var psi = new ProcessStartInfo();
            psi.FileName = payload;
            psi.WorkingDirectory = dir;
            psi.UseShellExecute = false;
            var quoted = new List<string>();
            foreach (string arg in args)
            {
                quoted.Add(arg.IndexOf(' ') >= 0 ? "\"" + arg.Replace("\"", "\\\"") + "\"" : arg);
            }
            psi.Arguments = string.Join(" ", quoted.ToArray());
            psi.EnvironmentVariables["TMP"] = dir;
            psi.EnvironmentVariables["TEMP"] = dir;
            string prevJavaOpts = Environment.GetEnvironmentVariable("JDK_JAVA_OPTIONS");
            psi.EnvironmentVariables["JDK_JAVA_OPTIONS"] =
                ((prevJavaOpts == null ? "" : prevJavaOpts + " ") +
                 "-Djava.io.tmpdir=\"" + dir + "\"").Trim();

            using (Process p = Process.Start(psi))
            {
                p.WaitForExit();
                return p.ExitCode;
            }
        }
        finally
        {
            try { File.Delete(payload); } catch { }
        }
    }

    private static void ReadExact(Stream s, byte[] buf, int count)
    {
        int got = 0;
        while (got < count)
        {
            int n = s.Read(buf, got, count - got);
            if (n <= 0) throw new EndOfStreamException();
            got += n;
        }
    }
}
