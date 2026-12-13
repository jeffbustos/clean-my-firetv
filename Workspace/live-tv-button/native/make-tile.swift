import AppKit

let image = NSImage(size: NSSize(width: 640, height: 360), flipped: true) { rect in
    NSColor(srgbRed: 0.09, green: 0.15, blue: 0.22, alpha: 1).setFill()
    NSBezierPath(rect: rect).fill()
    NSColor.white.setStroke()
    let screen = NSBezierPath(roundedRect: NSRect(x: 267, y: 65, width: 106, height: 80), xRadius: 12, yRadius: 12)
    screen.lineWidth = 7
    screen.stroke()
    NSColor.white.setFill()
    NSBezierPath(roundedRect: NSRect(x: 300, y: 157, width: 40, height: 6), xRadius: 3, yRadius: 3).fill()
    let accent = NSColor(srgbRed: 0.40, green: 0.85, blue: 0.98, alpha: 1)
    accent.setFill()
    let play = NSBezierPath()
    play.move(to: NSPoint(x: 308, y: 86))
    play.line(to: NSPoint(x: 308, y: 125))
    play.line(to: NSPoint(x: 344, y: 105))
    play.close()
    play.fill()
    func label(_ text: String, y: CGFloat, size: CGFloat, color: NSColor) {
        let title = NSAttributedString(string: text, attributes: [
            .font: NSFont.systemFont(ofSize: size, weight: .semibold), .foregroundColor: color
        ])
        title.draw(at: NSPoint(x: (640 - title.size().width) / 2, y: y))
    }
    label("Amazon Live TV", y: 188, size: 47, color: .white)
    label("FIRE TV GUIDE", y: 255, size: 20, color: accent)
    return true
}
let rep = NSBitmapImageRep(data: image.tiffRepresentation!)!
try rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: CommandLine.arguments[1]))
