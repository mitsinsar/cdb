package com.mitsinsar.cdb.protocol.request

const val COMMAND_INFO = "info"
const val COMMAND_DUMP = "dump"
const val COMMAND_TAP = "tap"
const val COMMAND_SCREENSHOT = "screenshot"
const val COMMAND_WAIT = "wait"
const val COMMAND_TYPE = "type"
const val COMMAND_KEY = "key"
const val COMMAND_DOUBLE_TAP = "doubleTap"
const val COMMAND_RIGHT_CLICK = "rightClick"
const val COMMAND_HOVER = "hover"
const val COMMAND_LONG_PRESS = "longPress"
const val COMMAND_SCROLL = "scroll"
const val COMMAND_SCROLL_TO = "scrollTo"
const val COMMAND_SCROLL_UNTIL = "scrollUntil"
const val COMMAND_DRAG = "drag"
const val COMMAND_FIND = "find"
const val COMMAND_ASSERT = "assert"
const val COMMAND_CLIPBOARD_GET = "clipboardGet"
const val COMMAND_CLIPBOARD_SET = "clipboardSet"
const val COMMAND_PASTE = "paste"
const val COMMAND_LOGS = "logs"
const val COMMAND_QUIT = "quit"
const val COMMAND_WINDOWS = "windows"
const val COMMAND_WINDOW = "window"
const val COMMAND_DIALOG_CHOOSE = "dialogChoose"
const val COMMAND_DIALOG_CANCEL = "dialogCancel"
const val COMMAND_MENU = "menu"
const val COMMAND_MENU_INVOKE = "menuInvoke"
const val COMMAND_PROCESS = "process"
const val COMMAND_STATE = "state"
const val COMMAND_ROUTES = "routes"
const val COMMAND_OPEN = "open"

val SLICE_ONE_COMMANDS: List<String> = listOf(COMMAND_INFO, COMMAND_DUMP, COMMAND_TAP, COMMAND_SCREENSHOT)

val Command.wireName: String
    get() =
        when (this) {
            Command.Info -> COMMAND_INFO
            is Command.Dump -> COMMAND_DUMP
            is Command.Tap -> COMMAND_TAP
            is Command.Screenshot -> COMMAND_SCREENSHOT
            is Command.Wait -> COMMAND_WAIT
            is Command.Type -> COMMAND_TYPE
            is Command.Key -> COMMAND_KEY
            is Command.Find -> COMMAND_FIND
            is Command.Assert -> COMMAND_ASSERT
            is Command.Logs -> COMMAND_LOGS
            Command.Quit -> COMMAND_QUIT
            is Command.ProcessInfo -> COMMAND_PROCESS
            Command.ClipboardGet -> COMMAND_CLIPBOARD_GET
            is Command.ClipboardSet -> COMMAND_CLIPBOARD_SET
            is Command.Paste -> COMMAND_PASTE
            is Command.DoubleTap -> COMMAND_DOUBLE_TAP
            is Command.RightClick -> COMMAND_RIGHT_CLICK
            is Command.Hover -> COMMAND_HOVER
            is Command.LongPress -> COMMAND_LONG_PRESS
            is Command.Scroll -> COMMAND_SCROLL
            is Command.ScrollTo -> COMMAND_SCROLL_TO
            is Command.ScrollUntil -> COMMAND_SCROLL_UNTIL
            is Command.Drag -> COMMAND_DRAG
            Command.ListWindows -> COMMAND_WINDOWS
            is Command.ChangeWindow -> COMMAND_WINDOW
            is Command.DialogChoose -> COMMAND_DIALOG_CHOOSE
            is Command.DialogCancel -> COMMAND_DIALOG_CANCEL
            is Command.ListMenu -> COMMAND_MENU
            is Command.InvokeMenu -> COMMAND_MENU_INVOKE
            is Command.ReadState -> COMMAND_STATE
            Command.ListRoutes -> COMMAND_ROUTES
            is Command.Open -> COMMAND_OPEN
        }
