# 连点器(Android版)使用与构建说明

## 一、它是什么

　　一个免root的安卓连点器，基于无障碍服务(AccessibilityService)在指定屏幕坐标按设定频率模拟点击。手机独立运行，不需要电脑。功能对应PC版：坐标拾取、频率配置、开始/停止、悬浮控制面板。

## 二、目录结构

```
AutoClickerAndroid/
├── .github/workflows/build.yml    # GitHub Actions云编译配置
├── app/
│   ├── build.gradle.kts           # 模块级构建脚本
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/autoclicker/
│       │   ├── MainActivity.kt          # 主界面与权限引导
│       │   ├── AutoClickerService.kt    # 无障碍服务：执行点击
│       │   └── FloatingControlService.kt# 悬浮控制面板
│       └── res/                         # 布局与资源
├── build.gradle.kts               # 项目级构建脚本
└── settings.gradle.kts
```

## 三、云编译出APK(本机无Android环境)

　　本机没有Android SDK与Gradle，因此用GitHub的免费云编译。步骤如下。

　　1）注册一个GitHub账号(github.com)，登录后点右上角“+”→“New repository”，仓库名填 `autoclicker`，其他保持默认，点“Create repository”。

　　2）把本文件夹的全部内容上传到仓库。在该仓库页面点“uploading an existing file”，把 `AutoClickerAndroid` 目录里的所有文件和文件夹(含 `.github` 隐藏文件夹)全选拖进去，点“Commit changes”。注意要上传文件夹里的内容，不是把 `AutoClickerAndroid` 这个外层文件夹整个传上去。

　　3）上传后自动触发编译，也可点顶部“Actions”标签，左侧选“Build APK”，点右侧“Run workflow”→“Run workflow”。

　　4）等待约3~5分钟。编译完成后进入该次运行详情页，页面底部“Artifacts”区有 `AutoClicker-APK`，点击下载并解压，得到 `app-debug.apk`。

　　5）把apk传到手机安装。若提示“禁止安装未知来源应用”，在系统设置里允许该安装来源即可。

## 四、手机上使用

　　1）打开App，点“1. 开启无障碍服务”，在系统设置里找到“连点器”并打开开关。部分国产机型(小米/华为/OPPO等)还需额外打开“允许模拟点击”或“无障碍服务自启动”选项。

　　2）点“2. 授予悬浮窗权限”，允许本App显示悬浮窗。

　　3）回到App，在“点击参数”里填X/Y坐标、频率(次/秒)和按下时长，点“保存配置”。X/Y坐标可用悬浮面板的“拾取坐标”按钮在屏幕上点选，更直观。

　　4）点“启动悬浮控制面板”，屏幕上出现可拖动的面板：“开始/停止”切换连点，“拾取坐标”在屏幕点一下记录坐标，“退出”关闭面板。

## 五、注意事项

　　1）屏幕坐标是绝对像素，改变分辨率或旋转屏幕后需重新拾取坐标。返回主界面并不要杀掉App进程，否则无障碍服务会被系统回收。

　　2）安卓13及以上若通知权限被拒，悬浮服务仍可运行，只是状态栏不显示通知。

　　3）与PC版相同：网游/竞技类游戏普遍检测模拟点击与无障碍服务，存在封号风险，请自行评估。

　　4）默认配置：坐标(500,500)、频率10次/秒、按下时长30ms。频率换算为间隔，最小10ms(即最高100次/秒)。
