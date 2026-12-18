import UIKit
import SwiftUI
import Shared
import Photos

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        #if DEBUG
        return MainViewControllerKt.MainViewController(demo: true, writer: LibraryWriter())
        #else
        return MainViewControllerKt.MainViewController(demo: false, writer: LibraryWriter())
        #endif
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}

private final class LibraryWriter: PhotoWriter {
    func write(data: Data, completion: @escaping (SaveResult) -> Void) {
        let manage = PHPhotoLibrary.authorizationStatus(for: .readWrite) == .authorized
        let perform: (PHAuthorizationStatus) -> Void = { status in
            guard status == .authorized || status == .limited else {
                completion(status == .notDetermined ? .cancelled : .denied)
                return
            }
            var album: PHAssetCollection?
            if manage {
                let options = PHFetchOptions()
                options.predicate = NSPredicate(format: "title == %@", "FramePick")
                album = PHAssetCollection.fetchAssetCollections(
                    with: .album, subtype: .albumRegular, options: options
                ).firstObject
            }
            var addedToAlbum = false
            PHPhotoLibrary.shared().performChanges {
                let asset = PHAssetCreationRequest.forAsset()
                asset.addResource(with: .photo, data: data, options: nil)
                guard manage, let item = asset.placeholderForCreatedAsset else { return }
                let request: PHAssetCollectionChangeRequest?
                if let album = album {
                    request = PHAssetCollectionChangeRequest(for: album)
                } else {
                    request = PHAssetCollectionChangeRequest.creationRequestForAssetCollection(withTitle: "FramePick")
                }
                request?.addAssets([item] as NSArray)
                addedToAlbum = request != nil
            } completionHandler: { success, error in
                let result: SaveResult
                if success {
                    result = addedToAlbum ? .album : .library
                } else if let failure = error as NSError? {
                    switch (failure.domain, failure.code) {
                    case (NSCocoaErrorDomain, NSFileWriteOutOfSpaceError),
                         (PHPhotosErrorDomain, PHPhotosError.Code.notEnoughSpace.rawValue):
                        result = .full
                    case (PHPhotosErrorDomain, PHPhotosError.Code.userCancelled.rawValue):
                        result = .cancelled
                    default:
                        result = .failed
                    }
                } else {
                    result = .unknown
                }
                DispatchQueue.main.async { completion(result) }
            }
        }
        if manage {
            perform(.authorized)
        } else {
            PHPhotoLibrary.requestAuthorization(for: .addOnly) { status in
                DispatchQueue.main.async { perform(status) }
            }
        }
    }
}
