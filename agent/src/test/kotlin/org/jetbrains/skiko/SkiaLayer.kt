package org.jetbrains.skiko

import javax.swing.JPanel

// Stands in for Skiko's layer, which is not on the test classpath: cdb recognises Compose's drawing component by
// this class name.
class SkiaLayer : JPanel()
