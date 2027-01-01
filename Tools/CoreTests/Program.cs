using System;
using IronRift.Tests;
try { Console.WriteLine(CoreTestSuite.Run()); return 0; }
catch(Exception e) { Console.Error.WriteLine(e); return 1; }
