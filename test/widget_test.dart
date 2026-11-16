import 'package:flutter_test/flutter_test.dart';
import 'package:smart_e_voting_bem_dpm/main.dart';

void main() {
  testWidgets('Smart E-Voting smoke test - Login screen loads', (WidgetTester tester) async {
    // Build our app and trigger a frame.
    await tester.pumpWidget(const SmartEVotingApp());

    // Verify that the title and login widgets appear
    expect(find.text('PEMIRA KAMPUS 2026'), findsOneWidget);
    expect(find.text('Autentikasi Pemilih'), findsOneWidget);
    expect(find.text('Masuk & Beri Suara'), findsOneWidget);
  });
}
