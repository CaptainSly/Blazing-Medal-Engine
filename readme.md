# Blazing Medal Engine

The Blazing Medal Engine is a Native Java PC Port of [Fire Emblem Sacred Stones](https://en.wikipedia.org/wiki/Fire_Emblem:_The_Sacred_Stones) on the GBA.

It's written on top of the [UPF](https://github.com/CaptainSly/Untitled-Porting-Framework), or Untitled Porting Framework. The framework is in active development alongside BME. The [Fire Emblem Sacred Stones Decomp](https://github.com/FireEmblemUniverse/fireemblem8u) was used to create the port, by translating the C code and assembly to Java.

The code has quite a few different easter eggs thrown through out it, in the form of references to a lot of different media and stuff I enjoy. Some gets logged, some are just comments. Consider it a little treat of my devolvement into madness while writing the code

# Current Status

We're drawing the Map. That's about it right now.

![cursor_image_test](readme_images/Cursor_Sprite_Test.png)

The following is implemented and working:

# System Requirements

Ram: Sure.

Graphics Card: Anything that supports OpenGL 4.6

# Build Instructions

## Linux
Run `./gradlew installDist`. The folder that gets created is located inside the `./upf-core/build/install` folder, when we refer to the `./blazing-medal` folder we really mean `./upf-core/build/install/blazing-medal-engine/bin/blazing-medal` folder. Place your Fire Emblem Sacred Stones cart inside the `./blazing-medal/data` folder under the name, `fe8.gba`. Execute the file by running `./blazing-medal-engine` The cart can be removed after the game has fully launched and the `sacred.udh` file exists. The game runs completely off the `sacred.udh` file.

## MacOS
See below

## Windows
See below

# FAQ

**Q:** Was AI used at all in the making of this port?

**A:** As an assistant only. I use Claude, but I do not allow Claude to write any code. It can provide pseudo code, but can't write to any files, nor provide compilable Java Code. I started this port to do two things. Build a modular porting framework for different types of Console PC Ports, and to learn more about game development and design.

**Q:** Do you provide the assets?

**A:** No. You'll need to have a *legal* copy of Fire Emblem Sacred Stones for the GBA. The Blazing Medal Engine will rip the assets from the cart, repacking them into a `.udh` file, or Untitled Porting Data Holder file.

**Q:** Is there a Windows Binary?

**A:** Not built. If you clone the project, you can provide the Windows natives for LWJGL3, but at this point in time, I'm not sure if there is Linux semantics pushed in the code. I use Linux as my daily driver, not Windows.

**Q:** Will there be a MacOS Binary?

**A:** Nope, and I don't plan on making one either. The GBA Shaders are utilizing OpenGL 4.6 by choice, and MacOS dropped support for OpenGL during version 4.1.

**Q:** Can I use UPF to port a game myself?

**A:** Yes! Check out [UPF](https://github.com/CaptainSly/Untitled-Porting-Framework) to get started.

**Q:** What can I do with modding?

**A:** When the port is functional, and has been modernized you should be able to create custom items, weapons, classes, skills, enemies, etc. But currently, nothing. The current scope right now is to port the code, then once it's functional, modernize the code so it's no longer using GBA style functionality, and uses more modern game dev approach. Allowing for finer grain control over the data, while still functioning the way the game played on the GBA.

# License
"Copyright (C) 2026 Azraein".

"Fire Emblem Sacred Stones" Game Assets are not covered by the license and are not redistributed.

Do not use the names "Blazing Medal Engine" or "UPF" as your own in forks.

Fire Emblem Sacred Stones belongs to Intelligent Systems and was published by Nintendo.

# References
- [Severed Chains - Legend of Dragoon PC Port](https://github.com/Legend-of-Dragoon-Modding/Severed-Chains)
- [Fire Emblem Sacred Stones Decomp](https://github.com/FireEmblemUniverse/fireemblem8u)
- [Mitochondrial Engine](https://github.com/CaptainSly/Mitochondrial-Engine)