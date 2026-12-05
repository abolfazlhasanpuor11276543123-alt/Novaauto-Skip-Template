import SwiftUI

enum NovaTab: String, CaseIterable, Identifiable {
    case home = "خانه"
    case instagram = "اینستاگرام"
    case inbox = "گفتگوها"
    case publish = "انتشار"
    case comments = "کامنت‌ها"
    case automation = "اتوماسیون"
    case health = "سلامت"
    case settings = "تنظیمات"
    case profile = "پروفایل"

    var id: String { rawValue }

    var icon: String {
        switch self {
        case .home: return "house.fill"
        case .instagram: return "camera.fill"
        case .inbox: return "bubble.left.and.bubble.right.fill"
        case .publish: return "plus.square.fill"
        case .comments: return "text.bubble.fill"
        case .automation: return "gearshape.2.fill"
        case .health: return "heart.text.square.fill"
        case .settings: return "slider.horizontal.3"
        case .profile: return "person.crop.circle.fill"
        }
    }
}

struct ContentView: View {
    @State private var selectedTab: NovaTab = .home
    @State private var showMore = false

    private let mainTabs: [NovaTab] = [
        .home, .instagram, .inbox, .publish
    ]

    private let moreTabs: [NovaTab] = [
        .comments, .automation, .health, .settings, .profile
    ]

    var body: some View {
        VStack(spacing: 0) {
            header

            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    pageContent
                }
                .padding(18)
            }

            navigationBar
        }
        .background(Color.primary.opacity(0.025).ignoresSafeArea())
        .foregroundColor(.primary)
        .animation(.spring(response: 0.38, dampingFraction: 0.82), value: selectedTab)
        .animation(.spring(response: 0.38, dampingFraction: 0.82), value: showMore)
    }

    private var header: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("NOVAUTO")
                    .font(.system(size: 23, weight: .bold))

                Text(selectedTab.rawValue)
                    .font(.system(size: 13))
                    .foregroundColor(.secondary)
            }

            Spacer()

            Button {
                selectedTab = .profile
                showMore = false
            } label: {
                Image(systemName: "person.crop.circle.fill")
                    .font(.system(size: 27))
                    .foregroundColor(.primary)
                    .padding(10)
                    .background(.ultraThinMaterial, in: Circle())
            }
        }
        .padding(.horizontal, 20)
        .padding(.top, 14)
        .padding(.bottom, 12)
    }

    @ViewBuilder
    private var pageContent: some View {
        switch selectedTab {
        case .home:
            homePage
        case .instagram:
            sectionPage("اینستاگرام", subtitle: "مدیریت حساب‌های اینستاگرام", icon: "camera.fill")
        case .inbox:
            sectionPage("گفتگوها", subtitle: "مدیریت پیام‌ها و گفتگوها", icon: "bubble.left.and.bubble.right.fill")
        case .publish:
            sectionPage("انتشار", subtitle: "مدیریت محتوای قابل انتشار", icon: "plus.square.fill")
        case .comments:
            sectionPage("کامنت‌ها", subtitle: "مدیریت دیدگاه‌ها", icon: "text.bubble.fill")
        case .automation:
            sectionPage("اتوماسیون", subtitle: "مدیریت فرایندهای خودکار", icon: "gearshape.2.fill")
        case .health:
            sectionPage("سلامت", subtitle: "وضعیت و گزارش سرویس‌ها", icon: "heart.text.square.fill")
        case .settings:
            sectionPage("تنظیمات", subtitle: "تنظیمات رابط کاربری و برنامه", icon: "slider.horizontal.3")
        case .profile:
            sectionPage("پروفایل", subtitle: "اطلاعات حساب کاربری", icon: "person.crop.circle.fill")
        }
    }

    private var homePage: some View {
        VStack(alignment: .leading, spacing: 18) {
            GlassCard {
                VStack(alignment: .leading, spacing: 12) {
                    Text("به Novaauto خوش آمدی")
                        .font(.system(size: 23, weight: .bold))

                    Text("مرکز مدیریت فعالیت‌های دیجیتال تو")
                        .font(.system(size: 14))
                        .foregroundColor(.secondary)

                    HStack {
                        Image(systemName: "sparkles")
                        Text("تجربه یکپارچه Novaauto")
                    }
                    .font(.system(size: 13, weight: .medium))
                    .padding(.top, 8)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }

            Text("دسترسی سریع")
                .font(.system(size: 18, weight: .bold))

            LazyVGrid(
                columns: [
                    GridItem(.flexible()),
                    GridItem(.flexible())
                ],
                spacing: 12
            ) {
                ForEach(mainTabs) { tab in
                    Button {
                        selectedTab = tab
                        showMore = false
                    } label: {
                        GlassCard {
                            VStack(alignment: .leading, spacing: 14) {
                                Image(systemName: tab.icon)
                                    .font(.system(size: 23))
                                    .foregroundColor(.accentColor)

                                Text(tab.rawValue)
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundColor(.primary)
                            }
                            .frame(maxWidth: .infinity, minHeight: 75, alignment: .leading)
                        }
                    }
                    .buttonStyle(.plain)
                }
            }

            GlassCard {
                HStack(spacing: 12) {
                    Image(systemName: "info.circle.fill")
                        .font(.system(size: 22))
                        .foregroundColor(.accentColor)

                    VStack(alignment: .leading, spacing: 5) {
                        Text("وضعیت برنامه")
                            .font(.system(size: 15, weight: .semibold))

                        Text("پوسته اولیه Novaauto")
                            .font(.system(size: 12))
                            .foregroundColor(.secondary)
                    }
                    Spacer()
                }
            }
        }
    }

    private func sectionPage(
        _ title: String,
        subtitle: String,
        icon: String
    ) -> some View {
        GlassCard {
            VStack(alignment: .leading, spacing: 14) {
                Image(systemName: icon)
                    .font(.system(size: 34))
                    .foregroundColor(.accentColor)

                Text(title)
                    .font(.system(size: 22, weight: .bold))

                Text(subtitle)
                    .font(.system(size: 14))
                    .foregroundColor(.secondary)

                Text("بخش رابط کاربری آماده انتقال قابلیت‌های اصلی است.")
                    .font(.system(size: 12))
                    .foregroundColor(.secondary)
                    .padding(.top, 8)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var navigationBar: some View {
        HStack(spacing: 7) {
            ForEach(mainTabs) { tab in
                Button {
                    selectedTab = tab
                    showMore = false
                } label: {
                    VStack(spacing: 5) {
                        Image(systemName: tab.icon)
                            .font(.system(size: 17, weight: .semibold))

                        Text(tab.rawValue)
                            .font(.system(size: 9))
                    }
                    .foregroundColor(selectedTab == tab ? .primary : .secondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 11)
                    .background {
                        if selectedTab == tab {
                            Capsule()
                                .fill(.ultraThinMaterial)
                                .overlay {
                                    Capsule()
                                        .stroke(Color.primary.opacity(0.12), lineWidth: 1)
                                }
                        }
                    }
                }
                .buttonStyle(.plain)
            }

            Button {
                showMore.toggle()
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 20, weight: .bold))
                    .foregroundColor(.primary)
                    .frame(width: 45, height: 45)
                    .background(.ultraThinMaterial, in: Capsule())
                    .overlay {
                        Capsule()
                            .stroke(Color.primary.opacity(0.12), lineWidth: 1)
                    }
            }
            .buttonStyle(.plain)
        }
        .padding(8)
        .background(.ultraThinMaterial, in: Capsule())
        .overlay {
            Capsule()
                .stroke(Color.primary.opacity(0.12), lineWidth: 1)
        }
        .padding(.horizontal, 12)
        .padding(.bottom, 8)
        .overlay(alignment: .bottomTrailing) {
            if showMore {
                VStack(alignment: .leading, spacing: 4) {
                    ForEach(moreTabs) { tab in
                        Button {
                            selectedTab = tab
                            showMore = false
                        } label: {
                            HStack(spacing: 12) {
                                Image(systemName: tab.icon)
                                    .frame(width: 22)

                                Text(tab.rawValue)
                                    .font(.system(size: 14))

                                Spacer()
                            }
                            .foregroundColor(.primary)
                            .padding(12)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(8)
                .frame(width: 190)
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 23))
                .overlay {
                    RoundedRectangle(cornerRadius: 23)
                        .stroke(Color.primary.opacity(0.12), lineWidth: 1)
                }
                .padding(.trailing, 12)
                .padding(.bottom, 65)
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
    }
}

struct GlassCard<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        content
            .padding(18)
            .background(
                .ultraThinMaterial,
                in: RoundedRectangle(cornerRadius: 25)
            )
            .overlay {
                RoundedRectangle(cornerRadius: 25)
                    .stroke(Color.primary.opacity(0.10), lineWidth: 1)
            }
    }
}
