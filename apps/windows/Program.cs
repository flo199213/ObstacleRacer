using System;
using System.Windows.Forms;

namespace ObstacleRacer
{
    static class Program
    {
        [STAThread]
        static void Main()
        {
            Portable.Init();   // eingebettete Bibliotheken bereitstellen, bevor ShellForm (WebView2) geladen wird
            Run();
        }

        [System.Runtime.CompilerServices.MethodImpl(System.Runtime.CompilerServices.MethodImplOptions.NoInlining)]
        static void Run()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new ShellForm());
        }
    }
}
