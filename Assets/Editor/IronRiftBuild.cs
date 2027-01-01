#if UNITY_EDITOR
using System;
using System.IO;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEditor.Build.Reporting;
using UnityEngine;
using IronRift.Tests;

namespace IronRift.Editor {
    public static class IronRiftBuild {
        const string ScenePath="Assets/Scenes/Arena.unity";
        [MenuItem("Iron Rift/Open Arena Scene")]
        public static void OpenArena(){EditorSceneManager.OpenScene(ScenePath);}
        [MenuItem("Iron Rift/Run Core Tests")]
        public static void RunTests(){string result=CoreTestSuite.Run();Debug.Log(result);}
        [MenuItem("Iron Rift/Build Android APK")]
        public static void BuildAndroid(){
            if(!BuildPipeline.IsBuildTargetSupported(BuildTargetGroup.Android,BuildTarget.Android))
                throw new InvalidOperationException("Install Android Build Support, SDK & NDK Tools and OpenJDK in Unity Hub.");
            RunTests();
            PlayerSettings.companyName="IronRift";PlayerSettings.productName="Iron Rift";PlayerSettings.bundleVersion="0.1.0";
            PlayerSettings.SetApplicationIdentifier(BuildTargetGroup.Android,"com.ironrift.arcade");
            PlayerSettings.defaultInterfaceOrientation=UIOrientation.LandscapeLeft;
            PlayerSettings.Android.minSdkVersion=AndroidSdkVersions.AndroidApiLevel23;
            PlayerSettings.Android.targetSdkVersion=AndroidSdkVersions.AndroidApiLevelAuto;
            PlayerSettings.Android.bundleVersionCode=1;
            PlayerSettings.Android.useCustomKeystore=false;
            PlayerSettings.Android.forceInternetPermission=false;
            PlayerSettings.SetScriptingBackend(BuildTargetGroup.Android,ScriptingImplementation.IL2CPP);
            PlayerSettings.Android.targetArchitectures=AndroidArchitecture.ARM64;
            EditorUserBuildSettings.buildAppBundle=false;
            EditorUserBuildSettings.exportAsGoogleAndroidProject=false;
            EditorBuildSettings.scenes=new[]{new EditorBuildSettingsScene(ScenePath,true)};
            string projectRoot=Directory.GetParent(Application.dataPath).FullName;
            string output=Path.Combine(projectRoot,"Builds","IronRift-v0.1.0.apk");
            Directory.CreateDirectory(Path.GetDirectoryName(output));
            BuildReport report=BuildPipeline.BuildPlayer(new BuildPlayerOptions{scenes=new[]{ScenePath},locationPathName=output,target=BuildTarget.Android,options=BuildOptions.None});
            if(report.summary.result!=BuildResult.Succeeded)throw new InvalidOperationException("Android build failed: "+report.summary.result);
            Debug.Log("APK ready: "+output+" ("+report.summary.totalSize+" bytes)");
        }
        // Hosted CI must return a nonzero exit code on any test or build failure.
        public static void BuildAndroidCI(){
            try{BuildAndroid();EditorApplication.Exit(0);}
            catch(Exception e){Debug.LogException(e);EditorApplication.Exit(1);}
        }
        // Optional CLI entry point: Unity -batchmode -quit -projectPath ... -buildTarget Android -executeMethod IronRift.Editor.IronRiftBuild.BuildAndroid
    }
}
#endif
