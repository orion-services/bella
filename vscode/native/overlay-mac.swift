import Cocoa
import ApplicationServices

enum PaneKind: String {
  case editor
  case terminal
}

final class ClickView: NSView {
  var onClick: (() -> Void)?

  override func acceptsFirstMouse(for event: NSEvent?) -> Bool {
    true
  }

  override func mouseDown(with event: NSEvent) {
    onClick?()
  }
}

final class OverlayController: NSObject {
  private let panel: NSPanel
  private let root = ClickView(frame: NSRect(x: 0, y: 0, width: 148, height: 28))
  private let titleLabel = NSTextField(labelWithString: "Add to Chat")
  private let shortcutLabel = NSTextField(labelWithString: "")
  private var visible = false
  private var pane: PaneKind = .editor
  private var timer: Timer?
  private var askedForAccessibility = false
  private var enabledManualAccessibility = false
  private var cachedPane: (kind: PaneKind, frame: NSRect, at: Date)?
  private var cachedTerminalPane: (frame: NSRect, at: Date)?
  private var mouseDownPoint: NSPoint?
  private var dragged = false
  private var terminalSelected = false
  private var mouseMonitor: Any?
  private var keyMonitor: Any?

  override init() {
    panel = NSPanel(
      contentRect: NSRect(x: 0, y: 0, width: 148, height: 28),
      styleMask: [.borderless, .nonactivatingPanel],
      backing: .buffered,
      defer: false
    )
    super.init()
    panel.isFloatingPanel = true
    panel.level = .statusBar
    panel.isOpaque = false
    panel.backgroundColor = .clear
    panel.hasShadow = true
    panel.hidesOnDeactivate = false
    panel.becomesKeyOnlyIfNeeded = true
    panel.collectionBehavior = [.canJoinAllSpaces, .fullScreenAuxiliary, .transient]
    panel.ignoresMouseEvents = false

    root.wantsLayer = true
    root.layer?.backgroundColor = NSColor(calibratedWhite: 0.16, alpha: 0.96).cgColor
    root.layer?.cornerRadius = 8
    root.layer?.borderWidth = 1
    root.layer?.borderColor = NSColor(calibratedWhite: 1, alpha: 0.08).cgColor
    root.onClick = { [weak self] in
      self?.handleClick()
    }

    titleLabel.font = NSFont.systemFont(ofSize: 12, weight: .medium)
    titleLabel.textColor = NSColor(calibratedWhite: 0.95, alpha: 1)
    titleLabel.backgroundColor = .clear
    titleLabel.isBezeled = false
    titleLabel.isEditable = false
    titleLabel.isSelectable = false
    titleLabel.refusesFirstResponder = true

    shortcutLabel.font = NSFont.systemFont(ofSize: 11, weight: .regular)
    shortcutLabel.textColor = NSColor(calibratedWhite: 0.72, alpha: 1)
    shortcutLabel.backgroundColor = .clear
    shortcutLabel.isBezeled = false
    shortcutLabel.isEditable = false
    shortcutLabel.isSelectable = false
    shortcutLabel.refusesFirstResponder = true

    root.addSubview(titleLabel)
    root.addSubview(shortcutLabel)
    panel.contentView = root
  }

  func start() {
    requestAccessibilityIfNeeded()
    startInputMonitors()
    timer = Timer.scheduledTimer(withTimeInterval: 0.2, repeats: true) { [weak self] _ in
      self?.repositionIfNeeded()
    }
    readStdin()
  }

  func show(title: String, shortcut: String, pane: PaneKind) {
    titleLabel.stringValue = title
    shortcutLabel.stringValue = shortcut
    if self.pane != pane {
      cachedPane = nil
    }
    self.pane = pane
    layoutLabels()
    visible = true
    repositionIfNeeded()
    panel.orderFrontRegardless()
  }

  func hide() {
    visible = false
    panel.orderOut(nil)
  }

  private func handleClick() {
    FileHandle.standardOutput.write(Data("CLICK\n".utf8))
  }

  private func startInputMonitors() {
    mouseMonitor = NSEvent.addGlobalMonitorForEvents(matching: [.leftMouseDown, .leftMouseDragged, .leftMouseUp]) { [weak self] event in
      DispatchQueue.main.async {
        self?.handleMouse(event)
      }
    }
    keyMonitor = NSEvent.addGlobalMonitorForEvents(matching: [.keyDown]) { [weak self] event in
      DispatchQueue.main.async {
        self?.handleKey(event)
      }
    }
  }

  private func handleMouse(_ event: NSEvent) {
    let point = NSEvent.mouseLocation
    switch event.type {
    case .leftMouseDown:
      mouseDownPoint = point
      dragged = false
    case .leftMouseDragged:
      if let start = mouseDownPoint, hypot(point.x - start.x, point.y - start.y) >= 4 {
        dragged = true
      }
    case .leftMouseUp:
      let start = mouseDownPoint ?? point
      let beganInTerminal = pointInTerminal(start)
      let endedInTerminal = pointInTerminal(point)
      if dragged && (beganInTerminal || endedInTerminal) {
        setTerminalSelected(true)
      } else if endedInTerminal && !dragged {
        setTerminalSelected(false)
      }
      mouseDownPoint = nil
      dragged = false
    default:
      break
    }
  }

  private func handleKey(_ event: NSEvent) {
    guard pointInTerminal(NSEvent.mouseLocation) || terminalSelected else {
      return
    }
    let flags = event.modifierFlags.intersection(.deviceIndependentFlagsMask)
    let key = event.keyCode
    let selectionKeys: Set<UInt16> = [123, 124, 125, 126, 115, 119, 116, 121]
    if flags.contains(.command) && event.charactersIgnoringModifiers == "a" {
      setTerminalSelected(true)
      return
    }
    if flags.contains(.shift) && selectionKeys.contains(key) {
      setTerminalSelected(true)
      return
    }
    if terminalSelected && !flags.contains(.command) && !flags.contains(.control) && !flags.contains(.shift) {
      setTerminalSelected(false)
    }
  }

  private func pointInTerminal(_ point: NSPoint) -> Bool {
    guard let frame = terminalPaneFrame() else {
      return false
    }
    return frame.contains(point)
  }

  private func terminalPaneFrame() -> NSRect? {
    if let cached = cachedTerminalPane, Date().timeIntervalSince(cached.at) < 0.5 {
      return cached.frame
    }
    guard let frame = paneFrame(.terminal) else {
      return cachedTerminalPane?.frame
    }
    cachedTerminalPane = (frame, Date())
    return frame
  }

  private func setTerminalSelected(_ selected: Bool) {
    if selected {
      terminalSelected = true
      FileHandle.standardOutput.write(Data("TERMSEL\t1\n".utf8))
      return
    }
    guard terminalSelected else {
      return
    }
    terminalSelected = false
    FileHandle.standardOutput.write(Data("TERMSEL\t0\n".utf8))
  }

  private func layoutLabels() {
    titleLabel.sizeToFit()
    shortcutLabel.sizeToFit()
    let padding: CGFloat = 10
    let gap: CGFloat = shortcutLabel.stringValue.isEmpty ? 0 : 8
    let width = padding + titleLabel.frame.width + gap + shortcutLabel.frame.width + padding
    let height: CGFloat = 28
    panel.setContentSize(NSSize(width: width, height: height))
    root.frame = NSRect(x: 0, y: 0, width: width, height: height)
    titleLabel.frame.origin = NSPoint(x: padding, y: (height - titleLabel.frame.height) / 2)
    shortcutLabel.frame.origin = NSPoint(
      x: padding + titleLabel.frame.width + gap,
      y: (height - shortcutLabel.frame.height) / 2
    )
  }

  private func repositionIfNeeded() {
    guard visible, let frame = targetFrame() else {
      return
    }
    let size = panel.frame.size
    let origin = NSPoint(
      x: frame.maxX - size.width - 12,
      y: frame.maxY - size.height - 10
    )
    panel.setFrame(NSRect(origin: origin, size: size), display: true)
  }

  private func targetFrame() -> NSRect? {
    if let cached = cachedPane, cached.kind == pane, Date().timeIntervalSince(cached.at) < 0.35 {
      return cached.frame
    }
    guard let frame = paneFrame(pane) else {
      return cachedPane?.kind == pane ? cachedPane?.frame : nil
    }
    cachedPane = (pane, frame, Date())
    return frame
  }

  func paneFrame(_ pane: PaneKind) -> NSRect? {
    requestAccessibilityIfNeeded()
    guard AXIsProcessTrusted(), let app = editorApp() else {
      return nil
    }
    let axApp = AXUIElementCreateApplication(app.processIdentifier)
    enableManualAccessibility(axApp)
    guard let window = focusedWindow(axApp), let windowFrame = axFrame(window) else {
      return nil
    }
    let nodes = collectNodes(window)
    let terminal = terminalPane(in: nodes, window: windowFrame)
    if pane == .terminal, let terminal {
      return cocoaRect(fromTopLeft: terminal)
    }
    if let editor = editorPane(in: nodes, window: windowFrame, terminal: terminal) {
      return cocoaRect(fromTopLeft: editor)
    }
    if pane == .terminal, let terminal {
      return cocoaRect(fromTopLeft: terminal)
    }
    return nil
  }

  private func terminalPane(in nodes: [AXNode], window: CGRect) -> CGRect? {
    let markers = nodes.filter { node in
      let blob = node.blob
      return blob.contains("terminal actions")
        || blob.contains("kill terminal")
        || blob.contains("focus terminal")
        || blob.contains("terminal (")
        || (node.role == "AXRadioButton" && blob.contains("terminal"))
    }
    var best: CGRect?
    for marker in markers {
      guard let pane = climbToPane(marker.element, window: window) else {
        continue
      }
      if best == nil || pane.width * pane.height > best!.width * best!.height {
        best = pane
      }
    }
    return best
  }

  private func editorPane(in nodes: [AXNode], window: CGRect, terminal: CGRect?) -> CGRect? {
    if let terminal {
      let candidates = nodes.compactMap { node -> CGRect? in
        let frame = node.frame
        guard frame.width >= 240, frame.height >= 120 else { return nil }
        guard abs(frame.minX - terminal.minX) <= 24, abs(frame.width - terminal.width) <= 48 else { return nil }
        guard frame.maxY <= terminal.minY + 12, frame.minY >= window.minY + 20 else { return nil }
        guard frame.maxY >= terminal.minY - 24 else { return nil }
        return frame
      }
      if let best = candidates.max(by: { $0.width * $0.height < $1.width * $1.height }) {
        return best
      }
    }

    let candidates = nodes.compactMap { node -> CGRect? in
      let frame = node.frame
      guard frame.width >= 280, frame.height >= 160 else { return nil }
      guard frame.minY >= window.minY + 24, frame.maxY <= window.maxY - 16 else { return nil }
      guard frame.width < window.width - 80 else { return nil }
      if let terminal, frame.minY >= terminal.minY - 4 {
        return nil
      }
      return frame
    }
    return candidates.max(by: { $0.width * $0.height < $1.width * $1.height })
  }

  private func climbToPane(_ element: AXUIElement, window: CGRect) -> CGRect? {
    var current = element
    var best: CGRect?
    for _ in 0..<16 {
      if let frame = axFrame(current),
         frame.width >= 240,
         frame.height >= 120,
         frame.height < window.height * 0.72,
         frame.width < window.width - 40 {
        best = frame
      }
      var parentRef: CFTypeRef?
      guard AXUIElementCopyAttributeValue(current, kAXParentAttribute as CFString, &parentRef) == .success,
            let parent = parentRef else {
        break
      }
      let parentElement = parent as! AXUIElement
      if let parentFrame = axFrame(parentElement),
         parentFrame.width >= window.width - 8,
         parentFrame.height >= window.height - 8 {
        break
      }
      if let best, let parentFrame = axFrame(parentElement), parentFrame.height > best.height * 1.55 {
        break
      }
      current = parentElement
    }
    return best
  }

  private func collectNodes(_ root: AXUIElement) -> [AXNode] {
    var nodes: [AXNode] = []
    var stack: [(AXUIElement, Int)] = [(root, 0)]
    while let (element, depth) = stack.popLast() {
      if nodes.count >= 8000 || depth > 32 {
        continue
      }
      if let frame = axFrame(element) {
        nodes.append(AXNode(
          element: element,
          role: axString(element, kAXRoleAttribute as String),
          title: axString(element, kAXTitleAttribute as String),
          desc: axString(element, kAXDescriptionAttribute as String),
          frame: frame
        ))
      }
      if let children = axChildren(element) {
        for child in children.reversed() {
          stack.append((child, depth + 1))
        }
      }
    }
    return nodes
  }

  private func editorApp() -> NSRunningApplication? {
    let names = Set(["Code", "Cursor", "Code - Insiders", "VSCodium"])
    if let front = NSWorkspace.shared.frontmostApplication,
       let name = front.localizedName,
       names.contains(name) {
      return front
    }
    return NSWorkspace.shared.runningApplications.first { app in
      guard let name = app.localizedName else {
        return false
      }
      return names.contains(name) && app.activationPolicy == .regular
    }
  }

  private func focusedWindow(_ axApp: AXUIElement) -> AXUIElement? {
    var windowRef: CFTypeRef?
    if AXUIElementCopyAttributeValue(axApp, kAXFocusedWindowAttribute as CFString, &windowRef) == .success,
       let windowRef {
      return (windowRef as! AXUIElement)
    }
    var windowsRef: CFTypeRef?
    guard AXUIElementCopyAttributeValue(axApp, kAXWindowsAttribute as CFString, &windowsRef) == .success,
          let windows = windowsRef as? [AXUIElement] else {
      return nil
    }
    return windows.first
  }

  private func enableManualAccessibility(_ axApp: AXUIElement) {
    guard !enabledManualAccessibility else {
      return
    }
    AXUIElementSetAttributeValue(axApp, "AXManualAccessibility" as CFString, kCFBooleanTrue)
    enabledManualAccessibility = true
  }

  private func requestAccessibilityIfNeeded() {
    if AXIsProcessTrusted() {
      return
    }
    guard !askedForAccessibility else {
      return
    }
    askedForAccessibility = true
    FileHandle.standardError.write(Data("Bella Overlay needs Accessibility permission to place Add to Chat on the editor or terminal.\n".utf8))
    let options = [kAXTrustedCheckOptionPrompt.takeUnretainedValue() as String: true] as CFDictionary
    AXIsProcessTrustedWithOptions(options)
  }

  private func readStdin() {
    DispatchQueue.global(qos: .userInitiated).async {
      while let line = readLine() {
        DispatchQueue.main.async {
          self.handle(line)
        }
      }
      DispatchQueue.main.async {
        NSApp.terminate(nil)
      }
    }
  }

  private func handle(_ line: String) {
    let parts = line.split(separator: "\t", omittingEmptySubsequences: false).map(String.init)
    guard let command = parts.first else {
      return
    }
    switch command {
    case "SHOW":
      let title = parts.count > 1 ? parts[1] : "Add to Chat"
      let shortcut = parts.count > 2 ? parts[2] : ""
      let pane = PaneKind(rawValue: parts.count > 3 ? parts[3] : "editor") ?? .editor
      show(title: title, shortcut: shortcut, pane: pane)
    case "HIDE":
      hide()
    case "QUIT":
      NSApp.terminate(nil)
    default:
      break
    }
  }
}

struct AXNode {
  let element: AXUIElement
  let role: String
  let title: String
  let desc: String
  let frame: CGRect

  var blob: String {
    "\(role) \(title) \(desc)".lowercased()
  }
}

func axString(_ element: AXUIElement, _ name: String) -> String {
  var value: CFTypeRef?
  guard AXUIElementCopyAttributeValue(element, name as CFString, &value) == .success else {
    return ""
  }
  return (value as? String) ?? ""
}

func axChildren(_ element: AXUIElement) -> [AXUIElement]? {
  var value: CFTypeRef?
  guard AXUIElementCopyAttributeValue(element, kAXChildrenAttribute as CFString, &value) == .success else {
    return nil
  }
  return value as? [AXUIElement]
}

func axFrame(_ element: AXUIElement) -> CGRect? {
  var positionRef: CFTypeRef?
  var sizeRef: CFTypeRef?
  guard AXUIElementCopyAttributeValue(element, kAXPositionAttribute as CFString, &positionRef) == .success,
        AXUIElementCopyAttributeValue(element, kAXSizeAttribute as CFString, &sizeRef) == .success,
        let positionValue = positionRef, let sizeValue = sizeRef else {
    return nil
  }
  var position = CGPoint.zero
  var size = CGSize.zero
  AXValueGetValue(positionValue as! AXValue, .cgPoint, &position)
  AXValueGetValue(sizeValue as! AXValue, .cgSize, &size)
  return CGRect(origin: position, size: size)
}

func cocoaRect(fromTopLeft rect: CGRect) -> NSRect {
  let primary = NSScreen.screens.first { $0.frame.origin == .zero } ?? NSScreen.screens[0]
  let y = primary.frame.maxY - rect.origin.y - rect.height
  return NSRect(x: rect.origin.x, y: y, width: rect.width, height: rect.height)
}

func probeIfNeeded() {
  let args = CommandLine.arguments
  guard let index = args.firstIndex(of: "--probe"), index + 1 < args.count else {
    return
  }
  let pane = PaneKind(rawValue: args[index + 1]) ?? .editor
  let controller = OverlayController()
  for _ in 0..<8 {
    if let frame = controller.paneFrame(pane) {
      print("\(pane.rawValue) x=\(Int(frame.origin.x)) y=\(Int(frame.origin.y)) w=\(Int(frame.width)) h=\(Int(frame.height))")
      exit(0)
    }
    Thread.sleep(forTimeInterval: 0.25)
  }
  fputs("pane not found\n", stderr)
  exit(2)
}

probeIfNeeded()

let app = NSApplication.shared
app.setActivationPolicy(.accessory)
let controller = OverlayController()
controller.start()
app.run()
