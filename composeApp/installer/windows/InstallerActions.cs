using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Runtime.InteropServices;
using Microsoft.Deployment.WindowsInstaller;

public static class InstallerActions
{
    // Runs from the completion page as the signed-in user, never from the elevated install sequence.
    [CustomAction]
    public static ActionResult CompleteInstallation(Session session)
    {
        string executable = Path.Combine(session["INSTALLDIR"], "Lasso.exe");
        try
        {
            if (session["LASSO_DESKTOP_SHORTCUT"] == "1")
            {
                object shell = Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
                object shortcut = null;
                try
                {
                    shortcut = shell.GetType().InvokeMember("CreateShortcut", BindingFlags.InvokeMethod,
                        null, shell, new object[] { Path.Combine(session["DesktopFolder"], "Lasso.lnk") });
                    Type type = shortcut.GetType();
                    type.InvokeMember("TargetPath", BindingFlags.SetProperty, null, shortcut, new object[] { executable });
                    type.InvokeMember("WorkingDirectory", BindingFlags.SetProperty, null, shortcut, new object[] { session["INSTALLDIR"] });
                    type.InvokeMember("IconLocation", BindingFlags.SetProperty, null, shortcut, new object[] { executable + ",0" });
                    type.InvokeMember("Save", BindingFlags.InvokeMethod, null, shortcut, null);
                }
                finally
                {
                    if (shortcut != null) Marshal.FinalReleaseComObject(shortcut);
                    Marshal.FinalReleaseComObject(shell);
                }
            }
        }
        catch (Exception error)
        {
            session.Log("Lasso desktop shortcut: " + error);
            using (var message = new Record(0))
            {
                message.FormatString = "Lasso se instaló correctamente, pero no se pudo crear el acceso directo en el escritorio.";
                session.Message(InstallMessage.Warning, message);
            }
        }

        if (session["LASSO_LAUNCH"] == "1")
        {
            try { Process.Start(new ProcessStartInfo(executable) { UseShellExecute = true, WorkingDirectory = session["INSTALLDIR"] }); }
            catch (Exception error)
            {
                session.Log("Lasso launch: " + error);
                using (var message = new Record(0))
                {
                    message.FormatString = "Lasso se instaló correctamente. Puedes abrirlo desde el menú Inicio.";
                    session.Message(InstallMessage.Warning, message);
                }
            }
        }
        return ActionResult.Success;
    }
}
