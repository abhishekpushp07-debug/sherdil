package app.sherdil.actors.rig.tools

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Pictures land here when a Gradle task of this build runs. */
val PICTURES = File("build/pictures")

class Cell(val label: String, val image: BufferedImage)

/** Saves pictures of one size as a labelled grid. */
fun sheet(name: String, columns: Int, cells: List<Cell>): File {
    val w = cells[0].image.width
    val h = cells[0].image.height
    val rows = (cells.size + columns - 1) / columns
    val image = BufferedImage(columns * (w + 4) - 4, rows * (h + 4) - 4, BufferedImage.TYPE_INT_RGB)
    val pen = image.createGraphics()
    pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    pen.font = Font(Font.SANS_SERIF, Font.BOLD, 15)
    for ((i, cell) in cells.withIndex()) {
        val x = i % columns * (w + 4)
        val y = i / columns * (h + 4)
        pen.drawImage(cell.image, x, y, null)
        pen.color = Color(0, 0, 0, 150)
        pen.fillRect(x, y, pen.fontMetrics.stringWidth(cell.label) + 12, 22)
        pen.color = Color.WHITE
        pen.drawString(cell.label, x + 6, y + 16)
    }
    pen.dispose()
    val file = PICTURES.resolve("$name.png")
    file.parentFile.mkdirs()
    ImageIO.write(image, "png", file)
    println("Picture: ${file.path}")
    return file
}

/** One picture. */
fun view(name: String, items: List<Item>, camera: Camera, width: Int = 900, height: Int = 900, light: Light = Light()): File =
    sheet(name, 1, listOf(Cell(name, draw(items, camera, width, height, light))))

/** A movement as a sheet of time-stamped frames from 0 to [seconds]. [scene] and [camera] are asked for each moment. */
fun watch(
    name: String, seconds: Double, frames: Int, columns: Int = 6, width: Int = 300, height: Int = 420, light: Light = Light(),
    camera: (Double) -> Camera, scene: (Double) -> List<Item>,
): File = sheet(name, columns, List(frames) { i ->
    val time = if (frames == 1) 0.0 else seconds * i / (frames - 1)
    Cell("%.2f s".format(time), draw(scene(time), camera(time), width, height, light))
})
