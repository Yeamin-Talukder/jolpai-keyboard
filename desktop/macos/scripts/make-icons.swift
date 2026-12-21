// Makes Jolpai for Mac's icons from the Jolpai logo (website/images/logo.svg), so the Mac app
// looks like the Android keyboard and the website:
//
//   AppIcon.icns      the olive tile, on Apple's icon grid
//   MenuIcon.pdf      the mark alone, black, for the menu bar (macOS tints it)
//   MenuIconAvro.pdf  the two keyboards in the menu bar: a rounded box with অ (Avro)
//   MenuIconBijoy.pdf   or ক (Bijoy), black, tinted by macOS
//
// Usage: swift make-icons.swift <logo.svg> <output folder>
import AppKit

let args = CommandLine.arguments
guard args.count == 3 else {
    print("usage: make-icons.swift <logo.svg> <output folder>")
    exit(2)
}
let logoURL = URL(fileURLWithPath: args[1])
let out = URL(fileURLWithPath: args[2], isDirectory: true)
let svg = try String(contentsOf: logoURL, encoding: .utf8)

func image(fromSVG text: String) -> NSImage {
    guard let img = NSImage(data: Data(text.utf8)) else { fatalError("could not read the SVG") }
    return img
}

func png(_ draw: (CGRect) -> Void, size: Int) -> Data {
    let rep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: size, pixelsHigh: size, bitsPerSample: 8,
                               samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB,
                               bytesPerRow: 0, bitsPerPixel: 0)!
    rep.size = NSSize(width: size, height: size)
    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)
    NSGraphicsContext.current?.imageInterpolation = .high
    draw(CGRect(x: 0, y: 0, width: size, height: size))
    NSGraphicsContext.restoreGraphicsState()
    return rep.representation(using: .png, properties: [:])!
}

func pdf(size: CGFloat, _ draw: (CGRect) -> Void) -> Data {
    let data = NSMutableData()
    var box = CGRect(x: 0, y: 0, width: size, height: size)
    let consumer = CGDataConsumer(data: data as CFMutableData)!
    let ctx = CGContext(consumer: consumer, mediaBox: &box, nil)!
    ctx.beginPDFPage(nil)
    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current = NSGraphicsContext(cgContext: ctx, flipped: false)
    draw(box)
    NSGraphicsContext.restoreGraphicsState()
    ctx.endPDFPage()
    ctx.closePDF()
    return data as Data
}

// ---- App icon: the tile fills Apple's 824/1024 icon body, centred.
let tile = image(fromSVG: svg)
let iconset = out.appendingPathComponent("AppIcon.iconset", isDirectory: true)
try? FileManager.default.removeItem(at: iconset)
try FileManager.default.createDirectory(at: iconset, withIntermediateDirectories: true)
for base in [16, 32, 128, 256, 512] {
    for scale in [1, 2] {
        let px = base * scale
        let data = png({ r in
            let inset = r.width * 100 / 1024
            tile.draw(in: r.insetBy(dx: inset, dy: inset))
        }, size: px)
        let name = scale == 1 ? "icon_\(base)x\(base).png" : "icon_\(base)x\(base)@2x.png"
        try data.write(to: iconset.appendingPathComponent(name))
    }
}
let iconutil = Process()
iconutil.executableURL = URL(fileURLWithPath: "/usr/bin/iconutil")
iconutil.arguments = ["-c", "icns", iconset.path, "-o", out.appendingPathComponent("AppIcon.icns").path]
try iconutil.run()
iconutil.waitUntilExit()
try? FileManager.default.removeItem(at: iconset)

// ---- Menu bar icon: the mark alone in black, without the tile.
// The mark's paths sit in the <g fill="#1e2118"> group; its box is x 2…30, y 1.9…29 of 32.
guard let start = svg.range(of: "<g fill=\"#1e2118\">"), let end = svg.range(of: "</g></g>") else {
    fatalError("unexpected logo.svg layout")
}
let paths = String(svg[start.upperBound..<end.lowerBound])
let markSVG = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="1.5 1.5 29 29"><g fill="#000">\(paths)</g></svg>
"""
let mark = image(fromSVG: markSVG)
try pdf(size: 18) { r in mark.draw(in: r.insetBy(dx: 1, dy: 1)) }.write(to: out.appendingPathComponent("MenuIcon.pdf"))

// ---- The two keyboards: a letter in a rounded box, so the menu bar shows which one is in use.
func letterIcon(_ letter: String) -> Data {
    pdf(size: 18) { r in
        let box = NSBezierPath(roundedRect: r.insetBy(dx: 1.5, dy: 2), xRadius: 3.5, yRadius: 3.5)
        box.lineWidth = 1.3
        NSColor.black.setStroke()
        box.stroke()
        let font = NSFont(name: "Kohinoor Bangla Semibold", size: 11.5) ?? .boldSystemFont(ofSize: 11.5)
        let text = NSAttributedString(string: letter, attributes: [.font: font, .foregroundColor: NSColor.black])
        let size = text.size()
        text.draw(at: NSPoint(x: r.midX - size.width / 2, y: r.midY - size.height / 2 + 0.5))
    }
}
try letterIcon("অ").write(to: out.appendingPathComponent("MenuIconAvro.pdf"))
try letterIcon("ক").write(to: out.appendingPathComponent("MenuIconBijoy.pdf"))

print("icons written to \(out.path)")
