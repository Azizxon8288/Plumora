// Renders the PNG scenes written by brand.py (run that script, not this one).
// Path data uses only absolute M, L, C and Z commands; colours are #AARRGGBB.

import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

struct Layer: Decodable {
    let d: String
    let fill: String?
    let stroke: String?
    let width: Double?
}

struct Scene: Decodable {
    let file: String
    let width: Int
    let height: Int
    let window: [Double]
    let opaque: Bool
    let layers: [Layer]
}

enum RenderError: Error {
    case badPath(String)
    case badColor(String)
    case cannotWrite(String)
}

func color(_ hex: String) throws -> CGColor {
    guard hex.count == 9, hex.hasPrefix("#"), let value = UInt32(hex.dropFirst(), radix: 16) else {
        throw RenderError.badColor(hex)
    }
    let channel = { (shift: UInt32) in CGFloat((value >> shift) & 0xFF) / 255 }
    return CGColor(srgbRed: channel(16), green: channel(8), blue: channel(0), alpha: channel(24))
}

func path(_ data: String) throws -> CGPath {
    let tokens = data.split(whereSeparator: { $0 == " " || $0 == "," }).map(String.init)
    let result = CGMutablePath()
    var index = 0
    func number() throws -> CGFloat {
        guard index < tokens.count, let value = Double(tokens[index]) else { throw RenderError.badPath(data) }
        index += 1
        return CGFloat(value)
    }
    while index < tokens.count {
        let command = tokens[index]
        index += 1
        switch command {
        case "M": result.move(to: CGPoint(x: try number(), y: try number()))
        case "L": result.addLine(to: CGPoint(x: try number(), y: try number()))
        case "C":
            let c1 = CGPoint(x: try number(), y: try number())
            let c2 = CGPoint(x: try number(), y: try number())
            result.addCurve(to: CGPoint(x: try number(), y: try number()), control1: c1, control2: c2)
        case "Z": result.closeSubpath()
        default: throw RenderError.badPath(data)
        }
    }
    return result
}

func render(_ scene: Scene) throws {
    let alpha: CGImageAlphaInfo = scene.opaque ? .noneSkipLast : .premultipliedLast
    guard let space = CGColorSpace(name: CGColorSpace.sRGB),
          let context = CGContext(
              data: nil, width: scene.width, height: scene.height, bitsPerComponent: 8, bytesPerRow: 0,
              space: space, bitmapInfo: alpha.rawValue
          ) else { throw RenderError.cannotWrite(scene.file) }
    context.setAllowsAntialiasing(true)
    context.setShouldAntialias(true)
    context.interpolationQuality = .high
    // The scene's coordinates grow downwards, as on Android; Core Graphics grows upwards.
    context.translateBy(x: 0, y: CGFloat(scene.height))
    context.scaleBy(x: 1, y: -1)
    let scale = CGFloat(scene.width) / CGFloat(scene.window[2])
    context.scaleBy(x: scale, y: scale)
    context.translateBy(x: -CGFloat(scene.window[0]), y: -CGFloat(scene.window[1]))
    for layer in scene.layers {
        context.addPath(try path(layer.d))
        if let fill = layer.fill {
            context.setFillColor(try color(fill))
            context.fillPath()
        } else if let stroke = layer.stroke {
            context.setStrokeColor(try color(stroke))
            context.setLineWidth(CGFloat(layer.width ?? 1))
            context.setLineCap(.round)
            context.setLineJoin(.round)
            context.strokePath()
        }
    }
    guard let image = context.makeImage() else { throw RenderError.cannotWrite(scene.file) }
    let url = URL(fileURLWithPath: scene.file)
    try FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    guard let destination = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil) else {
        throw RenderError.cannotWrite(scene.file)
    }
    CGImageDestinationAddImage(destination, image, nil)
    guard CGImageDestinationFinalize(destination) else { throw RenderError.cannotWrite(scene.file) }
    print("wrote \(scene.width)x\(scene.height) \(scene.file)")
}

let scenes = try JSONDecoder().decode([Scene].self, from: Data(contentsOf: URL(fileURLWithPath: CommandLine.arguments[1])))
for scene in scenes {
    try render(scene)
}
