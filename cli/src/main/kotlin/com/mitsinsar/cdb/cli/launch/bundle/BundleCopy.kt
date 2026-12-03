package com.mitsinsar.cdb.cli.launch.bundle

import com.mitsinsar.cdb.cli.discovery.createOwnerOnlyDirectories
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.BasicFileAttributes

private const val COPIES_FOLDER = "copies"
private const val FRESH_COPY_MS = 60_000L

internal data class CopyRetention(
    val isInUse: (Path) -> Boolean,
    val nowMs: Long,
)

internal data class BundleCopy(
    val source: Path,
    val destination: Path,
)

internal fun bundleCopyOf(
    bundle: AppBundle,
    cdbHome: Path,
    launchId: String,
): BundleCopy = BundleCopy(bundle.folders.appDirectory, cdbHome.resolve(COPIES_FOLDER).resolve(launchId))

internal fun AppBundle.runningFrom(copy: BundleCopy): AppBundle =
    copy(folders = folders.copy(appDirectory = copy.destination))

internal fun copyAppFolder(copy: BundleCopy) {
    createOwnerOnlyDirectories(copy.destination)
    Files.walkFileTree(
        copy.source,
        object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(
                directory: Path,
                attributes: BasicFileAttributes,
            ): FileVisitResult {
                Files.createDirectories(copy.destination.resolve(copy.source.relativize(directory).toString()))
                return FileVisitResult.CONTINUE
            }

            override fun visitFile(
                file: Path,
                attributes: BasicFileAttributes,
            ): FileVisitResult {
                val target = copy.destination.resolve(copy.source.relativize(file).toString())
                Files.copy(file, target, StandardCopyOption.COPY_ATTRIBUTES, LinkOption.NOFOLLOW_LINKS)
                return FileVisitResult.CONTINUE
            }
        },
    )
}

internal fun removeOtherCopies(
    current: BundleCopy,
    retention: CopyRetention,
) {
    val copiesFolder = current.destination.parent
    if (!Files.isDirectory(copiesFolder)) return
    val others = Files.list(copiesFolder).use { paths -> paths.filter(Files::isDirectory).toList() }
    others.filter { folder -> folder != current.destination && isUnused(folder, retention) }.forEach(::deleteFolder)
}

// A launch that has copied but not yet started its process shows up in no port file or command line.
private fun isUnused(
    folder: Path,
    retention: CopyRetention,
): Boolean {
    val modifiedMs = lastModifiedMsOf(folder) ?: return false
    return retention.nowMs - modifiedMs >= FRESH_COPY_MS && !retention.isInUse(folder)
}

// Another launch pruning at the same time may have removed the folder since it was listed.
private fun lastModifiedMsOf(folder: Path): Long? =
    try {
        Files.getLastModifiedTime(folder).toMillis()
    } catch (_: NoSuchFileException) {
        null
    }

// A folder that cannot be deleted now is retried by the next launch, so it is not worth failing this one.
internal fun deleteFolder(folder: Path) {
    try {
        Files.walkFileTree(
            folder,
            object : SimpleFileVisitor<Path>() {
                override fun visitFile(
                    file: Path,
                    attributes: BasicFileAttributes,
                ): FileVisitResult {
                    Files.delete(file)
                    return FileVisitResult.CONTINUE
                }

                override fun postVisitDirectory(
                    directory: Path,
                    error: IOException?,
                ): FileVisitResult {
                    Files.delete(directory)
                    return FileVisitResult.CONTINUE
                }
            },
        )
    } catch (_: IOException) {
    }
}
