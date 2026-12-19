// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

/// Modern geometric typography tokens matching JoQR's Android visual identity.
/// Uses SF Pro Rounded as a crisp native match with clean hierarchy and dynamic sizing.
enum JoQrFont {
    static let brandTitle = Font.system(.title2, design: .rounded).weight(.bold)
    static let sectionTitle = Font.system(.headline, design: .rounded).weight(.bold)
    static let cardTitle = Font.system(.subheadline, design: .rounded).weight(.semibold)
    static let body = Font.system(.body, design: .rounded)
    static let caption = Font.system(.caption, design: .rounded)
    static let micro = Font.system(size: 10, weight: .medium, design: .rounded)
    static let ctaBadge = Font.system(size: 13, weight: .heavy, design: .rounded)
}
